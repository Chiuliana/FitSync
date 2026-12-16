package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.application.CreateRecipeHandler;
import com.fitsync.nutrition.application.GetDailyTargetHandler;
import com.fitsync.nutrition.application.GetNutritionDayHandler;
import com.fitsync.nutrition.application.GetRecipeHandler;
import com.fitsync.nutrition.application.LogMealHandler;
import com.fitsync.nutrition.application.LogWaterHandler;
import com.fitsync.nutrition.application.RecalculateDailyTargetHandler;
import com.fitsync.nutrition.application.SearchFoodsHandler;
import com.fitsync.nutrition.application.SetDailyTargetHandler;
import com.fitsync.nutrition.domain.ClientProfiles;
import com.fitsync.nutrition.domain.ClientWeights;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import java.net.http.HttpClient;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.fitsync.nutrition.application.ImportFoodsHandler;
import com.fitsync.nutrition.application.SaveFoodHandler;
import com.fitsync.sharedkernel.CommandDispatcher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Plugs the Nutrition use cases into Spring. The handlers carry no Spring annotations, so they are declared here
 * with the adapters that implement their ports.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(OpenFoodFactsProperties.class)
class NutritionConfiguration {

    @Bean
    SearchFoodsHandler searchFoodsHandler(FoodRepository foods, FoodCatalog externalCatalog,
                                          CommandDispatcher commands) {
        return new SearchFoodsHandler(foods, externalCatalog, commands);
    }

    @Bean
    ImportFoodsHandler importFoodsHandler(FoodRepository foods) {
        return new ImportFoodsHandler(foods);
    }

    @Bean
    CreateRecipeHandler createRecipeHandler(RecipeRepository recipes, FoodRepository foods) {
        return new CreateRecipeHandler(recipes, foods);
    }

    @Bean
    GetRecipeHandler getRecipeHandler(RecipeRepository recipes) {
        return new GetRecipeHandler(recipes);
    }

    @Bean
    LogMealHandler logMealHandler(MealEntryRepository meals, FoodRepository foods, RecipeRepository recipes,
                                  DailyTargetRepository targets, DomainEventDispatcher events, Clock clock) {
        return new LogMealHandler(meals, foods, recipes, targets, events, clock);
    }

    @Bean
    LogWaterHandler logWaterHandler(WaterEntryRepository water, Clock clock) {
        return new LogWaterHandler(water, clock);
    }

    @Bean
    GetNutritionDayHandler getNutritionDayHandler(MealEntryRepository meals, WaterEntryRepository water,
                                                  DailyTargetRepository targets) {
        return new GetNutritionDayHandler(meals, water, targets);
    }

    /** The daily target: Strategy (pattern 10) and Abstract Factory (pattern 4) together (FR-12, FR-13). */
    @Bean
    SetDailyTargetHandler setDailyTargetHandler(DailyTargetRepository targets, ClientProfiles profiles,
                                                ClientWeights weights, Clock clock) {
        return new SetDailyTargetHandler(targets, profiles, weights, clock);
    }

    @Bean
    RecalculateDailyTargetHandler recalculateDailyTargetHandler(DailyTargetRepository targets,
                                                                SetDailyTargetHandler setTarget) {
        return new RecalculateDailyTargetHandler(targets, setTarget);
    }

    @Bean
    GetDailyTargetHandler getDailyTargetHandler(DailyTargetRepository targets) {
        return new GetDailyTargetHandler(targets);
    }

    /**
     * The external food database (pattern 7): Open Food Facts when enabled; otherwise a catalogue that finds nothing,
     * so the search uses only the local foods. The handler cannot tell the difference.
     * <p>
     * Spring Framework's own {@code RestClient.builder()} is used: Spring Boot 4 moved its auto-configured builder to a
     * separate starter, which this single client does not need.
     */
    @Bean
    FoodCatalog externalFoodCatalog(OpenFoodFactsProperties properties) {
        if (!properties.enabled()) {
            return (search, limit) -> List.of();
        }
        var connection = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        var requests = new JdkClientHttpRequestFactory(connection);
        requests.setReadTimeout(properties.readTimeout());
        return new OpenFoodFactsAdapter(RestClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .requestFactory(requests)
                .build());
    }

    @Bean
    SaveFoodHandler saveFoodHandler(FoodRepository foods) {
        return new SaveFoodHandler(foods);
    }
}
