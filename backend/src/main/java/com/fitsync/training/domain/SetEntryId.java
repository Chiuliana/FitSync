package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * Identity of one logged set. Undo/redo (FR-07) uses it to find the set to edit or remove.
 */
public record SetEntryId(UUID value) implements ValueObject {

    public SetEntryId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static SetEntryId newId() {
        return new SetEntryId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
