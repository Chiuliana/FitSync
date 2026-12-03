package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.util.Locale;

/** The meal an entry belongs to (FR-10; specification, section 9: MealEntry.MealType), in the order of the day. */
public enum MealType {
    BREAKFAST, LUNCH, DINNER, SNACK;

    /** A meal type typed by a client, in any letter case: an error instead of an exception when it is unknown. */
    public static Result<MealType> parse(String raw) {
        if (raw == null) {
            return Result.failure(NutritionErrors.MEAL_TYPE_INVALID);
        }
        try {
            return Result.success(valueOf(raw.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Result.failure(NutritionErrors.MEAL_TYPE_INVALID);
        }
    }
}
