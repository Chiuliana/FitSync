package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link PlanExercise} inside its template, so one exercise of one day can be personalised (FR-17). */
public record PlanExerciseId(UUID value) implements ValueObject {

    public PlanExerciseId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PlanExerciseId newId() {
        return new PlanExerciseId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
