package com.fitsync.nutrition.infrastructure;

import com.fitsync.nutrition.application.SearchFoodsHandler;
import com.fitsync.nutrition.domain.FoodRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the Nutrition use cases into Spring. The handlers carry no Spring annotations, so they are declared here
 * with the adapters that implement their ports.
 */
@Configuration(proxyBeanMethods = false)
class NutritionConfiguration {

    @Bean
    SearchFoodsHandler searchFoodsHandler(FoodRepository foods) {
        return new SearchFoodsHandler(foods);
    }
}
