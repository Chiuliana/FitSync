package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * Identity of one exercise inside a workout session (the same exercise can appear in many sessions).
 */
public record SessionExerciseId(UUID value) implements ValueObject {

    public SessionExerciseId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static SessionExerciseId newId() {
        return new SessionExerciseId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
