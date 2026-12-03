package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a progression suggestion (FR-09). The coach approves a suggestion by this id (FR-18, week 5). */
public record ProgressionSuggestionId(UUID value) implements ValueObject {

    public ProgressionSuggestionId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static ProgressionSuggestionId newId() {
        return new ProgressionSuggestionId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
