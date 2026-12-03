package com.fitsync.nutrition.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Use case FR-11: a client creates a recipe from foods and their own recipes. {@code clientId} comes from the access
 * token, never from the request body (NFR-02).
 */
public record CreateRecipeCommand(UUID clientId, String name, List<Item> items)
        implements Command<Result<RecipeView>> {

    /** One ingredient: a food <i>or</i> one of the client's recipes, and how many grams of it. */
    public record Item(UUID foodId, UUID recipeId, BigDecimal grams) {
    }
}
