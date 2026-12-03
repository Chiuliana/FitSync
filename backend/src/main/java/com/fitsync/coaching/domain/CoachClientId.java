package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a {@link CoachClient} link. */
public record CoachClientId(UUID value) implements ValueObject {

    public CoachClientId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static CoachClientId newId() {
        return new CoachClientId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
