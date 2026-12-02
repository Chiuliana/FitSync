package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * Identity of a workout session. Created by the domain, so a new session is complete at once.
 */
public record WorkoutSessionId(UUID value) implements ValueObject {

    public WorkoutSessionId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static WorkoutSessionId newId() {
        return new WorkoutSessionId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
