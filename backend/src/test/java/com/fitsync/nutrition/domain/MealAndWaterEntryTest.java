package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-10, FR-13: what a client ate and drank, with the macros worked out once, when logged. */
class MealAndWaterEntryTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final LogDate TODAY = new LogDate(LocalDate.of(2026, 12, 3));
    private static final Instant NOW = Instant.parse("2026-12-03T07:30:00Z");

    private static final Food OATS = Food.local(FoodId.newId(), "Oats, rolled", Macros.of("379", "13.2", "67.7", "6.5"));
    private static final Food MILK = Food.local(FoodId.newId(), "Milk", Macros.of("47", "3.4", "4.8", "1.5"));
    private static final Food BANANA = Food.local(FoodId.newId(), "Banana", Macros.of("89", "1.1", "22.8", "0.3"));

    @Test
    void aFoodMealIsTheFoodsValuesScaledToTheGrams() {
        var meal = MealEntry.ofFood(MealEntryId.newId(), ANA, TODAY, MealType.BREAKFAST, OATS, Grams.of("40"), NOW);

        assertThat(meal.source()).isEqualTo(MealEntry.Source.FOOD);
        assertThat(meal.foodId()).hasValue(OATS.id());
        assertThat(meal.recipeId()).isEmpty();
        assertThat(meal.name()).isEqualTo("Oats, rolled");
        assertThat(meal.macros()).isEqualTo(Macros.of("151.6", "5.28", "27.08", "2.6"));
    }

    @Test
    void aRecipeMealIsItsShareOfTheWholeTree() {
        var porridge = Recipe.create(RecipeId.newId(), ANA, "Porridge");
        porridge.add(new FoodPortion(OATS, Grams.of("40")));
        porridge.add(new FoodPortion(MILK, Grams.of("200")));
        porridge.add(new FoodPortion(BANANA, Grams.of("120")));

        // 270 g of the 360 g pot = three quarters of 352.40 kcal
        var meal = MealEntry.ofRecipe(MealEntryId.newId(), ANA, TODAY, MealType.BREAKFAST, porridge, Grams.of("270"), NOW);

        assertThat(meal.macros().kcal()).isEqualByComparingTo("264.30");
        assertThat(meal.recipeId()).hasValue(porridge.id());
        assertThat(meal.name()).isEqualTo("Porridge");
        var bobs = new ClientId(UUID.randomUUID());
        assertThatIllegalArgumentException().isThrownBy(() -> MealEntry.ofRecipe(MealEntryId.newId(), bobs, TODAY,
                MealType.LUNCH, porridge, Grams.of("100"), NOW));
    }

    @Test
    void theMacrosAreKeptAsTheyWereWhenLogged() {
        var smoothie = Recipe.create(RecipeId.newId(), ANA, "Smoothie");
        smoothie.add(new FoodPortion(BANANA, Grams.of("100")));
        var meal = MealEntry.ofRecipe(MealEntryId.newId(), ANA, TODAY, MealType.SNACK, smoothie, Grams.of("100"), NOW);

        smoothie.add(new FoodPortion(OATS, Grams.of("100")));               // the recipe changes afterwards

        assertThat(meal.macros().kcal()).isEqualByComparingTo("89.00");     // the history does not
    }

    @Test
    void aManualMealHasANameAndTheMacrosOfTheWholeAmount() {
        var pasta = MealEntry.manual(MealEntryId.newId(), ANA, TODAY, MealType.DINNER, " Restaurant pasta ",
                Macros.of("850", "30", "110", "28"), null, NOW).orElseThrow();

        assertThat(pasta.source()).isEqualTo(MealEntry.Source.MANUAL);
        assertThat(pasta.name()).isEqualTo("Restaurant pasta");
        assertThat(pasta.grams()).isEmpty();
        assertThat(pasta.macros().kcal()).isEqualByComparingTo("850");
    }

    @Test
    void aManualMealRefusesAMissingNameAndImpossibleAmounts() {
        assertThat(manual(" ", Macros.of("1", "1", "1", "1"))).isEqualTo(Result.failure(NutritionErrors.MEAL_NAME_INVALID));
        assertThat(manual("x".repeat(MealEntry.MAX_NAME_LENGTH + 1), Macros.ZERO))
                .isEqualTo(Result.failure(NutritionErrors.MEAL_NAME_INVALID));
        assertThat(manual(null, Macros.ZERO)).isEqualTo(Result.failure(NutritionErrors.MEAL_NAME_INVALID));
        assertThat(manual("Typo", Macros.of("10001", "1", "1", "1"))).isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
        assertThat(manual("Typo", Macros.of("1", "1001", "1", "1"))).isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
        assertThat(manual("Typo", Macros.of("1", "1", "1001", "1"))).isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
        assertThat(manual("Typo", Macros.of("1", "1", "1", "1001"))).isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
    }

    @Test
    void anEntryMustMatchItsSource() {
        assertThatIllegalArgumentException().isThrownBy(() -> MealEntry.reconstitute(MealEntryId.newId(), ANA, TODAY,
                MealType.LUNCH, MealEntry.Source.FOOD, null, null, "No food", Grams.of("1"), Macros.ZERO, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> MealEntry.reconstitute(MealEntryId.newId(), ANA, TODAY,
                MealType.LUNCH, MealEntry.Source.RECIPE, null, RecipeId.newId(), "No grams", null, Macros.ZERO, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> MealEntry.reconstitute(MealEntryId.newId(), ANA, TODAY,
                MealType.LUNCH, MealEntry.Source.MANUAL, OATS.id(), null, "Has a food", null, Macros.ZERO, NOW));
    }

    @Test
    void theDayIsTheClientsAndMayBeOneDayAheadOfTheServer() {
        var serverToday = LocalDate.of(2026, 12, 3);

        assertThat(LogDate.parse(serverToday, serverToday)).isEqualTo(Result.success(new LogDate(serverToday)));
        assertThat(LogDate.parse(serverToday.plusDays(1), serverToday).isSuccess()).isTrue();   // Bucharest after midnight
        assertThat(LogDate.parse(serverToday.minusDays(LogDate.MAX_DAYS_BACK), serverToday).isSuccess()).isTrue();
        assertThat(LogDate.parse(serverToday.plusDays(2), serverToday))
                .isEqualTo(Result.failure(NutritionErrors.LOG_DATE_INVALID));
        assertThat(LogDate.parse(serverToday.minusDays(LogDate.MAX_DAYS_BACK + 1), serverToday))
                .isEqualTo(Result.failure(NutritionErrors.LOG_DATE_INVALID));
        assertThat(LogDate.parse(null, serverToday)).isEqualTo(Result.failure(NutritionErrors.LOG_DATE_INVALID));
        assertThat(new LogDate(serverToday)).hasToString("2026-12-03");
    }

    @Test
    void mealTypesAreReadInAnyLetterCase() {
        assertThat(MealType.parse(" lunch ")).isEqualTo(Result.success(MealType.LUNCH));
        assertThat(MealType.parse("brunch")).isEqualTo(Result.failure(NutritionErrors.MEAL_TYPE_INVALID));
        assertThat(MealType.parse(null)).isEqualTo(Result.failure(NutritionErrors.MEAL_TYPE_INVALID));
    }

    @Test
    void typedMacrosGiveAnErrorInsteadOfAnException() {
        assertThat(Macros.parse(new BigDecimal("850"), BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO))
                .isEqualTo(Result.success(Macros.of("850", "10", "1", "0")));
        assertThat(Macros.parse(null, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO))
                .isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
        assertThat(Macros.parse(BigDecimal.ONE, new BigDecimal("-1"), BigDecimal.ONE, BigDecimal.ZERO))
                .isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
        assertThat(Macros.parse(BigDecimal.ONE, BigDecimal.ONE, new BigDecimal("1.001"), BigDecimal.ZERO))
                .isEqualTo(Result.failure(NutritionErrors.MACROS_INVALID));
    }

    @Test
    void waterIsOneDrinkOfOneTo3000Ml() {
        var glass = WaterEntry.log(WaterEntryId.newId(), ANA, TODAY, 250, NOW).orElseThrow();

        assertThat(glass.ml()).isEqualTo(250);
        assertThat(glass.date()).isEqualTo(TODAY);
        assertThat(WaterEntry.log(WaterEntryId.newId(), ANA, TODAY, 3000, NOW).isSuccess()).isTrue();
        assertThat(WaterEntry.log(WaterEntryId.newId(), ANA, TODAY, 0, NOW))
                .isEqualTo(Result.failure(NutritionErrors.WATER_ML_INVALID));
        assertThat(WaterEntry.log(WaterEntryId.newId(), ANA, TODAY, 3001, NOW))
                .isEqualTo(Result.failure(NutritionErrors.WATER_ML_INVALID));
        assertThat(WaterEntry.log(WaterEntryId.newId(), ANA, TODAY, null, NOW))
                .isEqualTo(Result.failure(NutritionErrors.WATER_ML_INVALID));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> WaterEntry.reconstitute(WaterEntryId.newId(), ANA, TODAY, -5, NOW));
    }

    private static Result<MealEntry> manual(String name, Macros macros) {
        return MealEntry.manual(MealEntryId.newId(), ANA, TODAY, MealType.DINNER, name, macros, null, NOW);
    }
}
