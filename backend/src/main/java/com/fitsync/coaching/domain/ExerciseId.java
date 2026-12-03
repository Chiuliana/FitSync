package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** An exercise of Training's catalogue, as Coaching refers to it: by id only, checked through {@link ExerciseCatalog}. */
public record ExerciseId(UUID value) implements ValueObject {

    public ExerciseId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
