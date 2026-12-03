package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a recipe (FR-11). */
public record RecipeId(UUID value) implements ValueObject {

    public RecipeId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static RecipeId newId() {
        return new RecipeId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
