package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodPortion;
import com.fitsync.nutrition.domain.FoodRepository;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.NutritionItem;
import com.fitsync.nutrition.domain.Recipe;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipePortion;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;

/**
 * Creates a client's recipe from foods of the catalogue and the client's own recipes (FR-11). Each ingredient is
 * checked and turned into a part of the Composite ({@link FoodPortion} or {@link RecipePortion}); the recipe itself
 * refuses a part that would make it contain itself. The first problem is returned and nothing is saved.
 * <p>
 * Only the client's own recipes can be used as sub-recipes (NFR-02): another client's recipe gets the same answer as a
 * recipe that does not exist.
 */
public final class CreateRecipeHandler implements CommandHandler<CreateRecipeCommand, Result<RecipeView>> {

    private final RecipeRepository recipes;
    private final FoodRepository foods;

    public CreateRecipeHandler(RecipeRepository recipes, FoodRepository foods) {
        this.recipes = recipes;
        this.foods = foods;
    }

    @Override
    public Class<CreateRecipeCommand> commandType() {
        return CreateRecipeCommand.class;
    }

    @Override
    public Result<RecipeView> handle(CreateRecipeCommand command) {
        var owner = new ClientId(command.clientId());
        if (command.items() == null || command.items().isEmpty()) {
            return Result.failure(NutritionErrors.RECIPE_EMPTY);
        }
        var created = Recipe.named(RecipeId.newId(), owner, command.name());
        if (created instanceof Result.Failure<Recipe>(var error)) {
            return Result.failure(error);
        }
        var recipe = created.orElseThrow();
        for (var item : command.items()) {
            var added = toPart(item, owner).flatMap(recipe::add);
            if (added instanceof Result.Failure<Recipe>(var error)) {
                return Result.failure(error);
            }
        }
        recipes.add(recipe);
        return Result.success(RecipeView.of(recipe));
    }

    /** One requested ingredient as a part of the Composite, or why it cannot be one. */
    private Result<NutritionItem> toPart(CreateRecipeCommand.Item item, ClientId owner) {
        if (item == null || (item.foodId() == null) == (item.recipeId() == null)) {
            return Result.failure(NutritionErrors.RECIPE_ITEM_INVALID);
        }
        return Grams.parse(item.grams()).flatMap(grams -> item.foodId() != null
                ? foods.findById(new FoodId(item.foodId()))
                        .<Result<NutritionItem>>map(food -> Result.success(new FoodPortion(food, grams)))
                        .orElseGet(() -> Result.failure(NutritionErrors.FOOD_NOT_FOUND))
                : recipes.findById(new RecipeId(item.recipeId()))
                        .filter(subRecipe -> subRecipe.isOwnedBy(owner))
                        .<Result<NutritionItem>>map(subRecipe -> Result.success(new RecipePortion(subRecipe, grams)))
                        .orElseGet(() -> Result.failure(NutritionErrors.RECIPE_NOT_FOUND)));
    }
}
