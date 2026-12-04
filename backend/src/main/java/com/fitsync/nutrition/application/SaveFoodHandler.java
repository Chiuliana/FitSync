package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Macros;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/**
 * Adds or corrects a food of the catalogue (FR-29). A food that came from Open Food Facts keeps its external id, so
 * the next search still recognises it; the id never changes, so logged meals and recipes keep pointing at it.
 */
public final class SaveFoodHandler implements CommandHandler<SaveFoodCommand, Result<FoodView>> {

    private final FoodRepository foods;

    public SaveFoodHandler(FoodRepository foods) {
        this.foods = foods;
    }

    @Override
    public Class<SaveFoodCommand> commandType() {
        return SaveFoodCommand.class;
    }

    @Override
    public Result<FoodView> handle(SaveFoodCommand command) {
        var name = command.name() == null ? "" : command.name().strip();
        if (name.isEmpty() || name.length() > Food.MAX_NAME_LENGTH) {
            return Result.failure(NutritionErrors.FOOD_INVALID);
        }
        var existing = command.id() == null ? null : foods.findById(new FoodId(command.id())).orElse(null);
        if (command.id() != null && existing == null) {
            return Result.failure(NutritionErrors.FOOD_NOT_FOUND);
        }
        return Macros.parse(command.kcal(), command.proteinG(), command.carbsG(), command.fatG())
                .flatMap(per100g -> {
                    Food food;
                    try {
                        var id = existing == null ? new FoodId(UUID.randomUUID()) : existing.id();
                        food = Food.reconstitute(id, name, per100g,
                                existing == null ? null : existing.externalId().orElse(null));
                    } catch (IllegalArgumentException impossible) {      // more than 900 kcal or 100 g of macros
                        return Result.failure(NutritionErrors.FOOD_INVALID);
                    }
                    foods.add(food);
                    return Result.success(FoodView.of(food));
                });
    }
}
