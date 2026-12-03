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

    public static final DomainError RECIPE_NAME_INVALID =
            new DomainError("nutrition.recipe.name.invalid",
                    "A recipe needs a name of 1 to " + Recipe.MAX_NAME_LENGTH + " characters");

    public static final DomainError RECIPE_EMPTY =
            new DomainError("nutrition.recipe.empty", "A recipe needs at least one ingredient");

    public static final DomainError RECIPE_ITEM_INVALID =
            new DomainError("nutrition.recipe.item.invalid",
                    "Each ingredient is either a food (foodId) or a recipe (recipeId), not both and not neither");

    public static final DomainError FOOD_NOT_FOUND =
            new DomainError("nutrition.food.not-found", "There is no such food in the catalogue");

    public static final DomainError RECIPE_NOT_FOUND =
            new DomainError("nutrition.recipe.not-found", "There is no such recipe");

    private NutritionErrors() {
    }
}
