package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.DomainError;

/** The business errors of the Nutrition module, each with a stable code that the frontend can rely on. */
public final class NutritionErrors {

    public static final DomainError FOOD_QUERY_INVALID =
            new DomainError("nutrition.food.query.invalid",
                    "Type " + FoodSearch.MIN_LENGTH + " to " + FoodSearch.MAX_LENGTH + " characters to search for a food");

    public static final DomainError GRAMS_INVALID =
            new DomainError("nutrition.grams.invalid",
                    "The amount must be greater than 0 and at most " + Grams.MAX + " g, with at most two decimals");

    public static final DomainError RECIPE_CONTAINS_ITSELF =
            new DomainError("nutrition.recipe.contains-itself",
                    "A recipe cannot contain itself, directly or through one of its sub-recipes");

    public static final DomainError RECIPE_TOO_MANY_ITEMS =
            new DomainError("nutrition.recipe.too-many-items",
                    "A recipe can have at most " + Recipe.MAX_ITEMS + " ingredients");

    private NutritionErrors() {
    }
}
