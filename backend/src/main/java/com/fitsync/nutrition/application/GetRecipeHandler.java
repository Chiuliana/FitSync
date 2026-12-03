package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.RecipeId;
import com.fitsync.nutrition.domain.RecipeRepository;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;

/**
 * Reads the client's recipes (FR-11). Another client's recipe gets the same answer as a recipe that does not exist,
 * "not found" (NFR-02): answering "forbidden" would tell a stranger that the id belongs to somebody's recipe.
 */
public final class GetRecipeHandler {

    private final RecipeRepository recipes;

    public GetRecipeHandler(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    public Result<RecipeView> handle(GetRecipeQuery query) {
        var client = new ClientId(query.clientId());
        return recipes.findById(new RecipeId(query.recipeId()))
                .filter(recipe -> recipe.isOwnedBy(client))
                .map(recipe -> Result.success(RecipeView.of(recipe)))
                .orElseGet(() -> Result.failure(NutritionErrors.RECIPE_NOT_FOUND));
    }

    /** All the client's recipes, by name. */
    public List<RecipeView> list(UUID clientId) {
        return recipes.findByOwner(new ClientId(clientId)).stream().map(RecipeView::of).toList();
    }
}
