package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.Result;

/**
 * How active the user is outside the gym. Nutrition multiplies the resting calories (BMR) by a factor
 * that depends on this level; the factors belong to Nutrition, not here.
 */
public enum ActivityLevel {
    SEDENTARY,
    LIGHT,
    MODERATE,
    ACTIVE,
    VERY_ACTIVE;

    public static Result<ActivityLevel> parse(String raw) {
        return Choices.parse(ActivityLevel.class, raw, IdentityErrors.ACTIVITY_LEVEL_UNKNOWN);
    }
}
