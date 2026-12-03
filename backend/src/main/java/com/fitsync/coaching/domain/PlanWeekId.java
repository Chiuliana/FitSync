package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link PlanWeek} inside its template. */
public record PlanWeekId(UUID value) implements ValueObject {

    public PlanWeekId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PlanWeekId newId() {
        return new PlanWeekId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
