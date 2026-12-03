package com.fitsync.social.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** A person in the Social module: the id of an Identity user account (no foreign key across modules). */
public record UserId(UUID value) implements ValueObject {

    public UserId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
