package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.DomainError;

/** The business errors of the Nutrition module, each with a stable code that the frontend can rely on. */
public final class NutritionErrors {

    public static final DomainError FOOD_QUERY_INVALID =
            new DomainError("nutrition.food.query.invalid",
                    "Type " + FoodSearch.MIN_LENGTH + " to " + FoodSearch.MAX_LENGTH + " characters to search for a food");

    private NutritionErrors() {
    }
}
