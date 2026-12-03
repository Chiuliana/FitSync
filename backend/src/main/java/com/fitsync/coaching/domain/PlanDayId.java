package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link PlanDay} inside its template. */
public record PlanDayId(UUID value) implements ValueObject {

    public PlanDayId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PlanDayId newId() {
        return new PlanDayId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
