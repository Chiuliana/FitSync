package com.fitsync.nutrition.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.nutrition.domain.BmrFormulaType;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.EnergyExpenditure;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodPortion;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.NutritionTarget;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.nutrition.domain.WaterEntry;
import com.fitsync.nutrition.domain.WaterEntryRepository;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.fitsync.nutrition.domain.DailyTargetReached;
import com.fitsync.sharedkernel.DomainEvent;
import org.junit.jupiter.api.Test;

/** FR-10, FR-13: logging meals and water, and adding up a day. */
class NutritionLogHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T07:30:00Z"), ZoneOffset.UTC);

    private static final Food OATS = Food.local(FoodId.newId(), "Oats, rolled", Macros.of("379", "13.2", "67.7", "6.5"));
    private static final Food BANANA = Food.local(FoodId.newId(), "Banana", Macros.of("89", "1.1", "22.8", "0.3"));

    private final InMemoryMeals meals = new InMemoryMeals();
    private final InMemoryWater water = new InMemoryWater();
    private final InMemoryRecipes recipes = new InMemoryRecipes();
    private final InMemoryTargets targets = new InMemoryTargets();
    private final List<DomainEvent> dispatched = new ArrayList<>();
    private final LogMealHandler logMeal = new LogMealHandler(meals, new InMemoryFoods(), recipes, targets,
            dispatched::add, CLOCK);
    private final LogWaterHandler logWater = new LogWaterHandler(water, CLOCK);
    private final GetNutritionDayHandler getDay = new GetNutritionDayHandler(meals, water, targets);

    @Test
    void logsAFoodARecipeAndAManualMeal() {
        var smoothie = Recipe.create(RecipeId.newId(), new ClientId(ANA), "Smoothie");
        smoothie.add(new FoodPortion(BANANA, Grams.of("200")));
        recipes.stored.add(smoothie);

        var oats = logMeal.handle(food("BREAKFAST", OATS.id().value(), "40")).orElseThrow();
        var shake = logMeal.handle(new LogMealCommand(ANA, TODAY, "snack", null, smoothie.id().value(),
                new BigDecimal("100"), null)).orElseThrow();
        var pasta = logMeal.handle(manual(new LogMealCommand.Manual("Restaurant pasta", new BigDecimal("850"),
                new BigDecimal("30"), new BigDecimal("110"), new BigDecimal("28")), null)).orElseThrow();

        assertThat(oats.source()).isEqualTo("FOOD");
        assertThat(oats.macros().kcal()).isEqualByComparingTo("151.60");
        assertThat(oats.loggedAt()).isEqualTo(CLOCK.instant());
        assertThat(shake.source()).isEqualTo("RECIPE");
        assertThat(shake.mealType()).isEqualTo("SNACK");
        assertThat(shake.macros().kcal()).isEqualByComparingTo("89.00");    // 100 g of the 200 g smoothie = 100 g of banana
        assertThat(pasta.source()).isEqualTo("MANUAL");
        assertThat(pasta.grams()).isNull();
        assertThat(meals.stored).hasSize(3);
    }

    @Test
    void refusesInvalidMealsAndSavesNothing() {
        var oats = OATS.id().value();
        var macros = new LogMealCommand.Manual("Pasta", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);

        assertRefused(new LogMealCommand(ANA, TODAY.plusDays(2), "LUNCH", oats, null, BigDecimal.TEN, null),
                NutritionErrors.LOG_DATE_INVALID);
        assertRefused(new LogMealCommand(ANA, null, "LUNCH", oats, null, BigDecimal.TEN, null),
                NutritionErrors.LOG_DATE_INVALID);
        assertRefused(food("BRUNCH", oats, "10"), NutritionErrors.MEAL_TYPE_INVALID);
        assertRefused(new LogMealCommand(ANA, TODAY, "LUNCH", null, null, BigDecimal.TEN, null),
                NutritionErrors.MEAL_SOURCE_INVALID);
        assertRefused(new LogMealCommand(ANA, TODAY, "LUNCH", oats, null, BigDecimal.TEN, macros),
                NutritionErrors.MEAL_SOURCE_INVALID);
        assertRefused(new LogMealCommand(ANA, TODAY, "LUNCH", oats, UUID.randomUUID(), BigDecimal.TEN, null),
                NutritionErrors.MEAL_SOURCE_INVALID);
        assertRefused(food("LUNCH", oats, null), NutritionErrors.GRAMS_INVALID);
        assertRefused(food("LUNCH", UUID.randomUUID(), "10"), NutritionErrors.FOOD_NOT_FOUND);
        assertRefused(new LogMealCommand(ANA, TODAY, "LUNCH", null, UUID.randomUUID(), BigDecimal.TEN, null),
                NutritionErrors.RECIPE_NOT_FOUND);
        assertRefused(manual(new LogMealCommand.Manual("Pasta", null, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE),
                null), NutritionErrors.MACROS_INVALID);
        assertRefused(manual(new LogMealCommand.Manual("", BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE,
                BigDecimal.ONE), null), NutritionErrors.MEAL_NAME_INVALID);
        assertRefused(manual(macros, BigDecimal.ZERO), NutritionErrors.GRAMS_INVALID);

        assertThat(meals.stored).isEmpty();
    }

    @Test
    void anotherClientsRecipeCannotBeEaten() {
        var bobsSmoothie = Recipe.create(RecipeId.newId(), new ClientId(UUID.randomUUID()), "Smoothie");
        bobsSmoothie.add(new FoodPortion(BANANA, Grams.of("200")));
        recipes.stored.add(bobsSmoothie);

        assertRefused(new LogMealCommand(ANA, TODAY, "SNACK", null, bobsSmoothie.id().value(), BigDecimal.TEN, null),
                NutritionErrors.RECIPE_NOT_FOUND);
    }

    @Test
    void logsWaterAndRefusesImpossibleAmounts() {
        assertThat(logWater.handle(new LogWaterCommand(ANA, TODAY, 250)).orElseThrow().ml()).isEqualTo(250);
        assertThat(logWater.handle(new LogWaterCommand(ANA, TODAY, 0)))
                .isEqualTo(Result.failure(NutritionErrors.WATER_ML_INVALID));
        assertThat(logWater.handle(new LogWaterCommand(ANA, TODAY.minusYears(2), 250)))
                .isEqualTo(Result.failure(NutritionErrors.LOG_DATE_INVALID));
        assertThat(water.stored).hasSize(1);
    }

    @Test
    void aDayAddsUpTheClientsMealsPerMealTypeAndTheirWater() {
        logMeal.handle(food("LUNCH", BANANA.id().value(), "100"));
        logMeal.handle(food("BREAKFAST", OATS.id().value(), "40"));
        logMeal.handle(food("BREAKFAST", BANANA.id().value(), "120"));
        logMeal.handle(new LogMealCommand(ANA, TODAY.minusDays(1), "DINNER", OATS.id().value(), null,
                BigDecimal.TEN, null));                                                   // another day
        logMeal.handle(new LogMealCommand(UUID.randomUUID(), TODAY, "DINNER", OATS.id().value(), null,
                BigDecimal.TEN, null));                                                   // another client
        logWater.handle(new LogWaterCommand(ANA, TODAY, 250));
        logWater.handle(new LogWaterCommand(ANA, TODAY, 500));

        var day = getDay.handle(new GetNutritionDayQuery(ANA, TODAY));

        // breakfast 151.60 + 106.80, lunch 89.00
        assertThat(day.total().kcal()).isEqualByComparingTo("347.40");
        assertThat(day.byMealType().keySet()).containsExactly("BREAKFAST", "LUNCH", "DINNER", "SNACK");
        assertThat(day.byMealType().get("BREAKFAST").kcal()).isEqualByComparingTo("258.40");
        assertThat(day.byMealType().get("LUNCH").kcal()).isEqualByComparingTo("89.00");
        assertThat(day.byMealType().get("DINNER").kcal()).isEqualByComparingTo("0");
        assertThat(day.meals()).extracting(MealView::mealType).containsExactly("BREAKFAST", "BREAKFAST", "LUNCH");
        assertThat(day.waterMl()).isEqualTo(750);
        assertThat(day.water()).hasSize(2);
    }

    @Test
    void aDayComparesWithTheClientsTargets() {
        targets.saved = DailyTarget.reconstitute(new ClientId(ANA), BmrFormulaType.MIFFLIN_ST_JEOR, null,
                new BigDecimal("60"), new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 2046),
                new NutritionTarget(Goal.MAINTAIN, BmrFormulaType.MIFFLIN_ST_JEOR, 2046, 108, 251, 68), 2100,
                CLOCK.instant());
        logMeal.handle(food("BREAKFAST", OATS.id().value(), "40"));          // 151.60 kcal
        logWater.handle(new LogWaterCommand(ANA, TODAY, 500));

        var target = getDay.handle(new GetNutritionDayQuery(ANA, TODAY)).target();

        assertThat(target.kcal()).isEqualTo(2046);
        assertThat(target.remainingKcal()).isEqualTo(2046 - 152);            // 151.60 rounds to 152
        assertThat(target.waterMl()).isEqualTo(2100);
        assertThat(target.remainingWaterMl()).isEqualTo(1600);
        assertThat(getDay.handle(new GetNutritionDayQuery(UUID.randomUUID(), TODAY)).target()).isNull();
    }

    @Test
    void theMealThatReachesTheCalorieTargetAnnouncesItOncePerDay() {
        anaHasATargetOf(400);

        logMeal.handle(food("BREAKFAST", OATS.id().value(), "80"));          // 303.20 kcal: below 400
        assertThat(dispatched).isEmpty();
        logMeal.handle(food("LUNCH", BANANA.id().value(), "120"));           // + 106.80 = 410.00: reached
        logMeal.handle(food("SNACK", BANANA.id().value(), "100"));           // already above: no second event
        logMeal.handle(new LogMealCommand(ANA, TODAY.minusDays(1), "DINNER",
                OATS.id().value(), null, new BigDecimal("110"), null));                     // 416.90 kcal on another day: its own event

        assertThat(dispatched).hasSize(2);
        assertThat(dispatched.getFirst()).isEqualTo(new DailyTargetReached(new ClientId(ANA), new LogDate(TODAY), 400,
                410, CLOCK.instant()));
        assertThat(((DailyTargetReached) dispatched.getLast()).date()).isEqualTo(new LogDate(TODAY.minusDays(1)));
    }

    @Test
    void withoutATargetNothingIsAnnounced() {
        logMeal.handle(food("BREAKFAST", OATS.id().value(), "1000"));

        assertThat(dispatched).isEmpty();
    }

    private void anaHasATargetOf(int kcal) {
        targets.saved = DailyTarget.reconstitute(new ClientId(ANA), BmrFormulaType.MIFFLIN_ST_JEOR, null,
                new BigDecimal("60"), new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, kcal, kcal),
                new NutritionTarget(Goal.MAINTAIN, BmrFormulaType.MIFFLIN_ST_JEOR, kcal, 30, 40, 10), 2100,
                CLOCK.instant());
    }

    @Test
    void anEmptyDayIsAllZeros() {
        var day = getDay.handle(new GetNutritionDayQuery(ANA, TODAY));

        assertThat(day.total()).isEqualTo(MacrosView.of(Macros.ZERO));
        assertThat(day.meals()).isEmpty();
        assertThat(day.waterMl()).isZero();
    }

    // --- helpers

    private void assertRefused(LogMealCommand command, DomainError error) {
        assertThat(logMeal.handle(command)).isEqualTo(Result.failure(error));
    }

    @Test
    void severalDaysAreTheSameAsEachDayAloneEmptyOnesIncluded() {
        logWater.handle(new LogWaterCommand(ANA, TODAY.minusDays(2), 250));
        logWater.handle(new LogWaterCommand(ANA, TODAY, 500));

        var days = getDay.handle(new GetNutritionDaysQuery(ANA, TODAY.minusDays(2), TODAY));

        assertThat(days).extracting(NutritionDayView::date)
                .containsExactly(TODAY.minusDays(2), TODAY.minusDays(1), TODAY);
        assertThat(days).extracting(NutritionDayView::waterMl).containsExactly(250, 0, 500);
        assertThat(days).allSatisfy(day ->
                assertThat(day).isEqualTo(getDay.handle(new GetNutritionDayQuery(ANA, day.date()))));
    }

    private static LogMealCommand food(String type, UUID foodId, String grams) {
        return new LogMealCommand(ANA, TODAY, type, foodId, null, grams == null ? null : new BigDecimal(grams), null);
    }

    private static LogMealCommand manual(LogMealCommand.Manual manual, BigDecimal grams) {
        return new LogMealCommand(ANA, TODAY, "DINNER", null, null, grams, manual);
    }

    private static final class InMemoryMeals implements MealEntryRepository {
        final List<MealEntry> stored = new ArrayList<>();

        @Override
        public void add(MealEntry entry) {
            stored.add(entry);
        }

        @Override
        public List<MealEntry> findByOwnerAndDate(ClientId owner, LogDate date) {
            return stored.stream().filter(e -> e.ownerId().equals(owner) && e.date().equals(date)).toList();
        }

        @Override
        public List<MealEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to) {
            return stored.stream().filter(e -> e.ownerId().equals(owner) && !e.date().value().isBefore(from.value())
                    && !e.date().value().isAfter(to.value())).toList();
        }
    }

    private static final class InMemoryWater implements WaterEntryRepository {
        final List<WaterEntry> stored = new ArrayList<>();

        @Override
        public void add(WaterEntry entry) {
            stored.add(entry);
        }

        @Override
        public List<WaterEntry> findByOwnerAndDate(ClientId owner, LogDate date) {
            return stored.stream().filter(e -> e.ownerId().equals(owner) && e.date().equals(date)).toList();
        }

        @Override
        public List<WaterEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to) {
            return stored.stream().filter(e -> e.ownerId().equals(owner) && !e.date().value().isBefore(from.value())
                    && !e.date().value().isAfter(to.value())).toList();
        }
    }

    private static final class InMemoryTargets implements DailyTargetRepository {
        DailyTarget saved;

        @Override
        public Optional<DailyTarget> findByOwner(ClientId owner) {
            return Optional.ofNullable(saved).filter(target -> target.ownerId().equals(owner));
        }

        @Override
        public void save(DailyTarget target) {
            saved = target;
        }
    }

    private static final class InMemoryRecipes implements RecipeRepository {
        final List<Recipe> stored = new ArrayList<>();

        @Override
        public Optional<Recipe> findById(RecipeId id) {
            return stored.stream().filter(r -> r.id().equals(id)).findFirst();
        }

        @Override
        public List<Recipe> findByOwner(ClientId owner) {
            return stored.stream().filter(r -> r.isOwnedBy(owner)).toList();
        }

        @Override
        public void add(Recipe recipe) {
            stored.add(recipe);
        }
    }

    private static final class InMemoryFoods implements FoodRepository {
        @Override
        public List<Food> search(FoodSearch search, int limit) {
            return List.of();
        }

        @Override
        public Optional<Food> findById(FoodId id) {
            return List.of(OATS, BANANA).stream().filter(f -> f.id().equals(id)).findFirst();
        }

        @Override
        public List<Food> findByExternalIds(Collection<String> externalIds) {
            return List.of();
        }

        @Override
        public void add(Food food) {
        }
    }
}
