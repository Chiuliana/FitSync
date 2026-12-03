package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a food in the catalogue (FR-10). */
public record FoodId(UUID value) implements ValueObject {

    public FoodId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static FoodId newId() {
        return new FoodId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
