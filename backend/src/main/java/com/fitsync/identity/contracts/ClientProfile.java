package com.fitsync.identity.contracts;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * A client's profile in plain JDK types (FR-03), so a reader needs nothing else from Identity. The choices travel as
 * their names; a reader translates them into its own types and decides what to do with a name it does not know.
 *
 * @param sex           {@code MALE} or {@code FEMALE}
 * @param activityLevel {@code SEDENTARY}, {@code LIGHT}, {@code MODERATE}, {@code ACTIVE} or {@code VERY_ACTIVE}
 * @param goal          {@code CUT}, {@code BULK} or {@code MAINTAIN}
 */
public record ClientProfile(UUID userId, LocalDate birthDate, String sex, int heightCm, String activityLevel,
                            String goal) {

    public ClientProfile {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(birthDate, "birthDate must not be null");
        Objects.requireNonNull(sex, "sex must not be null");
        Objects.requireNonNull(activityLevel, "activityLevel must not be null");
        Objects.requireNonNull(goal, "goal must not be null");
    }
}
