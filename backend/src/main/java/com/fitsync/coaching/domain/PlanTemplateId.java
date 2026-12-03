package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link PlanTemplate}. */
public record PlanTemplateId(UUID value) implements ValueObject {

    public PlanTemplateId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static PlanTemplateId newId() {
        return new PlanTemplateId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
