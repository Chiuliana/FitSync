package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.LogDate;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.MealEntryId;
import com.fitsync.nutrition.domain.MealEntryRepository;
import com.fitsync.nutrition.domain.MealType;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Logs a meal (FR-10): a food from the catalogue, one of the client's recipes, or a manual entry. The macros are
 * worked out here, once, and stored with the entry. When the meal takes the day's calories to the client's target,
 * {@link com.fitsync.nutrition.domain.DailyTargetReached} goes to the event dispatcher (FR-12; Observer, pattern 11).
 */
public final class LogMealHandler implements CommandHandler<LogMealCommand, Result<MealView>> {

    private final MealEntryRepository meals;
    private final FoodRepository foods;
    private final RecipeRepository recipes;
    private final DailyTargetRepository targets;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public LogMealHandler(MealEntryRepository meals, FoodRepository foods, RecipeRepository recipes,
                          DailyTargetRepository targets, DomainEventDispatcher events, Clock clock) {
        this.meals = meals;
        this.foods = foods;
        this.recipes = recipes;
        this.targets = targets;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<LogMealCommand> commandType() {
        return LogMealCommand.class;
    }

    @Override
    public Result<MealView> handle(LogMealCommand command) {
        var owner = new ClientId(command.clientId());
        var entry = LogDate.parse(command.date(), LocalDate.now(clock))
                .flatMap(date -> MealType.parse(command.mealType())
                        .flatMap(type -> toEntry(command, owner, date, type)));
        if (entry instanceof Result.Success<MealEntry>(var logged)) {
            var kcalBefore = meals.findByOwnerAndDate(owner, logged.date()).stream()
                    .map(meal -> meal.macros().kcal()).reduce(BigDecimal.ZERO, BigDecimal::add);
            meals.add(logged);
            targets.findByOwner(owner)
                    .flatMap(target -> target.reachedBy(logged.date(), kcalBefore,
                            kcalBefore.add(logged.macros().kcal()), clock.instant()))
                    .ifPresent(events::dispatch);
        }
        return entry.map(MealView::of);
    }

    private Result<MealEntry> toEntry(LogMealCommand command, ClientId owner, LogDate date, MealType type) {
        int sources = (command.foodId() != null ? 1 : 0) + (command.recipeId() != null ? 1 : 0)
                + (command.manual() != null ? 1 : 0);
        if (sources != 1) {
            return Result.failure(NutritionErrors.MEAL_SOURCE_INVALID);
        }
        var id = MealEntryId.newId();
        var now = clock.instant();
        if (command.manual() != null) {
            var manual = command.manual();
            var grams = command.grams() == null ? Result.<Grams>success(null) : Grams.parse(command.grams());
            return grams.flatMap(amount -> Macros.parse(manual.kcal(), manual.proteinG(), manual.carbsG(),
                            manual.fatG())
                    .flatMap(macros -> MealEntry.manual(id, owner, date, type, manual.name(), macros, amount, now)));
        }
        return Grams.parse(command.grams()).flatMap(grams -> command.foodId() != null
                ? foods.findById(new FoodId(command.foodId()))
                        .map(food -> Result.success(MealEntry.ofFood(id, owner, date, type, food, grams, now)))
                        .orElseGet(() -> Result.failure(NutritionErrors.FOOD_NOT_FOUND))
                : recipes.findById(new RecipeId(command.recipeId()))
                        .filter(recipe -> recipe.isOwnedBy(owner))
                        .map(recipe -> Result.success(MealEntry.ofRecipe(id, owner, date, type, recipe, grams, now)))
                        .orElseGet(() -> Result.failure(NutritionErrors.RECIPE_NOT_FOUND)));
    }
}
