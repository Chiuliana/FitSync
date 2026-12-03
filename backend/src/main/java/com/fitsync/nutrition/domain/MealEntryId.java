package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a meal entry (FR-10). */
public record MealEntryId(UUID value) implements ValueObject {

    public MealEntryId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static MealEntryId newId() {
        return new MealEntryId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
