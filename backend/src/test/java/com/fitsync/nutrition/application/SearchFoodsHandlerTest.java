package com.fitsync.nutrition.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** FR-10: searching the food catalogue, with a stand-in repository. */
class SearchFoodsHandlerTest {

    private static final Food OATS = Food.local(FoodId.newId(), "Oats, rolled", Macros.of("379", "13.2", "67.7", "6.5"));

    private final RecordingFoodRepository foods = new RecordingFoodRepository(OATS);
    private final SearchFoodsHandler handler = new SearchFoodsHandler(foods);

    @Test
    void returnsTheFoundFoodsWithTheirValuesPer100g() {
        var result = handler.handle(new SearchFoodsQuery(" oat ")).orElseThrow();

        assertThat(result).containsExactly(new FoodView(OATS.id().value(), "Oats, rolled", new BigDecimal("379.00"),
                new BigDecimal("13.20"), new BigDecimal("67.70"), new BigDecimal("6.50")));
        assertThat(foods.searches).containsExactly("oat");
        assertThat(foods.limits).containsExactly(SearchFoodsHandler.MAX_RESULTS);
    }

    @Test
    void anInvalidSearchIsRefusedBeforeAskingTheRepository() {
        assertThat(handler.handle(new SearchFoodsQuery("o")))
                .isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThat(foods.searches).isEmpty();
    }

    /** Returns its foods for any search, and writes down what it was asked. */
    private static final class RecordingFoodRepository implements FoodRepository {
        private final List<Food> foods;
        final List<String> searches = new ArrayList<>();
        final List<Integer> limits = new ArrayList<>();

        RecordingFoodRepository(Food... foods) {
            this.foods = List.of(foods);
        }

        @Override
        public List<Food> search(FoodSearch search, int limit) {
            searches.add(search.text());
            limits.add(limit);
            return foods;
        }

        @Override
        public Optional<Food> findById(FoodId id) {
            return foods.stream().filter(food -> food.id().equals(id)).findFirst();
        }
    }
}
