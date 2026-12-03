package com.fitsync.nutrition.domain;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/**
 * What Nutrition needs from the client's profile (FR-03, FR-12), in Nutrition's own types. It comes from Identity
 * through the {@link ClientProfiles} port and is translated at the border.
 */
public record BodyProfile(LocalDate birthDate, Sex sex, int heightCm, ActivityLevel activityLevel, Goal goal) {

    public BodyProfile {
        Objects.requireNonNull(birthDate, "birthDate must not be null");
        Objects.requireNonNull(sex, "sex must not be null");
        Objects.requireNonNull(activityLevel, "activityLevel must not be null");
        Objects.requireNonNull(goal, "goal must not be null");
    }

    /** Age in whole years on {@code today}: the formulas use the age now, not when the profile was filled in. */
    public int ageOn(LocalDate today) {
        return Period.between(birthDate, today).getYears();
    }
}
