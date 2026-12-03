package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;

/**
 * The text a client types to find a food (FR-10). At least two characters: one letter matches almost every food, and
 * from step 2 each search may also call Open Food Facts, which should not be asked for "a".
 */
public record FoodSearch(String text) implements ValueObject {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 100;

    public FoodSearch {
        if (text == null || text.strip().length() < MIN_LENGTH || text.strip().length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A food search needs " + MIN_LENGTH + " to " + MAX_LENGTH
                    + " characters");
        }
        text = text.strip();
    }

    /** The text typed by a client: an error instead of an exception when it is missing, too short or too long. */
    public static Result<FoodSearch> parse(String raw) {
        if (raw == null || raw.strip().length() < MIN_LENGTH || raw.strip().length() > MAX_LENGTH) {
            return Result.failure(NutritionErrors.FOOD_QUERY_INVALID);
        }
        return Result.success(new FoodSearch(raw));
    }
}
