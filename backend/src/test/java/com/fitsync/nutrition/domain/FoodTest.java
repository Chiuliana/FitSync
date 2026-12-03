package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** FR-10: a food of the catalogue, its values per 100 g, and the search text. */
class FoodTest {

    private static final Macros OATS = Macros.of("379", "13.2", "67.7", "6.5");

    @Test
    void aLocalFoodHasNoExternalId() {
        var food = Food.local(FoodId.newId(), "  Oats, rolled ", OATS);

        assertThat(food.name()).isEqualTo("Oats, rolled");
        assertThat(food.per100g()).isEqualTo(OATS);
        assertThat(food.externalId()).isEmpty();
    }

    @Test
    void aFoodFromTheExternalDatabaseKeepsItsId() {
        var food = Food.reconstitute(FoodId.newId(), "Oat flakes", OATS, "5000112637922");

        assertThat(food.externalId()).hasValue("5000112637922");
    }

    @Test
    void macrosAreExactAndKeptWithTwoDecimals() {
        var macros = Macros.of("379", "13.2", "67.7", "6.5");

        assertThat(macros).isEqualTo(Macros.of("379.00", "13.20", "67.70", "6.50"));
        assertThat(macros.totalGrams()).isEqualByComparingTo("87.4");
    }

    @Test
    void macrosAreNeverNegativeOrMorePreciseThanTwoDecimals() {
        assertThatIllegalArgumentException().isThrownBy(() -> Macros.of("-1", "0", "0", "0"));
        assertThatIllegalArgumentException().isThrownBy(() -> Macros.of("100", "1.234", "0", "0"));
    }

    @Test
    void oneHundredGramsCannotHoldMoreThanOneHundredGramsOfMacros() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Food.local(FoodId.newId(), "Impossible", Macros.of("500", "50", "40", "20")));
        // Pure fat is exactly 100 g of fat per 100 g, and is allowed.
        assertThat(Food.local(FoodId.newId(), "Olive oil", Macros.of("884", "0", "0", "100")).per100g().fatG())
                .isEqualByComparingTo("100");
    }

    @Test
    void noFoodHasMoreThanNineHundredKcalPer100g() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Food.local(FoodId.newId(), "Impossible", Macros.of("950", "0", "0", "100")));
    }

    @Test
    void aFoodNeedsAName() {
        assertThatIllegalArgumentException().isThrownBy(() -> Food.local(FoodId.newId(), " ", OATS));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Food.local(FoodId.newId(), "x".repeat(Food.MAX_NAME_LENGTH + 1), OATS));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Food.reconstitute(FoodId.newId(), "Oats", OATS, " "));
    }

    @Test
    void aSearchNeedsTwoToOneHundredCharacters() {
        assertThat(FoodSearch.parse("  oat ")).isEqualTo(Result.success(new FoodSearch("oat")));
        assertThat(FoodSearch.parse("a")).isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThat(FoodSearch.parse("   ")).isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThat(FoodSearch.parse(null)).isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThat(FoodSearch.parse("x".repeat(101))).isEqualTo(Result.failure(NutritionErrors.FOOD_QUERY_INVALID));
        assertThatIllegalArgumentException().isThrownBy(() -> new FoodSearch("a"));
        assertThat(Macros.ZERO.kcal()).isEqualTo(new BigDecimal("0.00"));
    }
}
