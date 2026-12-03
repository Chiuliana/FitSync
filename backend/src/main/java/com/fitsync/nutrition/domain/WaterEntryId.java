package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a water entry (FR-13). */
public record WaterEntryId(UUID value) implements ValueObject {

    public WaterEntryId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static WaterEntryId newId() {
        return new WaterEntryId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
