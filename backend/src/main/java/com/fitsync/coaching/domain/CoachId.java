package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** A coach: Identity's user id, kept as Coaching's own type (modules share no classes). */
public record CoachId(UUID value) implements ValueObject {

    public CoachId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
