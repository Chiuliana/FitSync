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

    public static final DomainError RECIPE_TOO_HEAVY =
            new DomainError("nutrition.recipe.too-heavy",
                    "A recipe can weigh at most " + Grams.MAX + " g in total; split it into smaller recipes");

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

    public static final DomainError LOG_DATE_INVALID =
            new DomainError("nutrition.date.invalid",
                    "The day must be given, at most one day ahead and at most " + LogDate.MAX_DAYS_BACK + " days ago");

    public static final DomainError MEAL_TYPE_INVALID =
            new DomainError("nutrition.meal.type.invalid", "The meal type must be BREAKFAST, LUNCH, DINNER or SNACK");

    public static final DomainError MEAL_SOURCE_INVALID =
            new DomainError("nutrition.meal.source.invalid",
                    "A meal is a food (foodId and grams), a recipe (recipeId and grams) or a manual entry, exactly one");

    public static final DomainError MEAL_NAME_INVALID =
            new DomainError("nutrition.meal.name.invalid",
                    "A manual entry needs a name of 1 to " + MealEntry.MAX_NAME_LENGTH + " characters");

    public static final DomainError MACROS_INVALID =
            new DomainError("nutrition.macros.invalid",
                    "Give kcal, protein, carbs and fat, each at least 0 with at most two decimals, at most "
                            + MealEntry.MAX_MANUAL_KCAL + " kcal and " + MealEntry.MAX_MANUAL_GRAMS + " g");

    public static final DomainError WATER_ML_INVALID =
            new DomainError("nutrition.water.ml.invalid", "Water must be 1 to " + WaterEntry.MAX_ML + " ml");

    public static final DomainError BODY_FAT_REQUIRED =
            new DomainError("nutrition.formula.body-fat-required",
                    "The Katch-McArdle formula needs your body fat percentage; choose another formula or give it");

    public static final DomainError FORMULA_UNKNOWN =
            new DomainError("nutrition.formula.unknown",
                    "The formula must be MIFFLIN_ST_JEOR, HARRIS_BENEDICT or KATCH_MCARDLE");

    public static final DomainError GOAL_UNKNOWN =
            new DomainError("nutrition.goal.unknown", "The goal must be CUT, BULK or MAINTAIN");

    public static final DomainError BODY_FAT_INVALID =
            new DomainError("nutrition.body-fat.invalid",
                    "Body fat must be 3 to 70 %, with at most one decimal");

    public static final DomainError PROFILE_MISSING =
            new DomainError("nutrition.target.profile-missing",
                    "Fill in your profile (birth date, sex, height, activity level, goal) to get a target");

    public static final DomainError WEIGHT_MISSING =
            new DomainError("nutrition.target.weight-missing", "Log your body weight to get a target");

    public static final DomainError TARGET_NOT_SET =
            new DomainError("nutrition.target.not-set", "You have not set a daily target yet");

    public static final DomainError FOOD_INVALID =
            new DomainError("nutrition.food.invalid",
                    "A food needs a name of 1 to " + Food.MAX_NAME_LENGTH + " characters and per 100 g at most "
                            + "900 kcal and at most 100 g of protein, carbs and fat together");

    private NutritionErrors() {
    }
}
