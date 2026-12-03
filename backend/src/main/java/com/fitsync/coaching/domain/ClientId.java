package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** A client: Identity's user id, kept as Coaching's own type (modules share no classes). */
public record ClientId(UUID value) implements ValueObject {

    public ClientId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
