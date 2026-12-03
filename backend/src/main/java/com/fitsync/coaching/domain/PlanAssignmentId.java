package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link PlanAssignment}. */
public record PlanAssignmentId(UUID value) implements ValueObject {

    public PlanAssignmentId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PlanAssignmentId newId() {
        return new PlanAssignmentId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
