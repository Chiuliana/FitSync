package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of a weigh-in (FR-14). */
public record BodyWeightId(UUID value) implements ValueObject {

    public BodyWeightId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static BodyWeightId newId() {
        return new BodyWeightId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
