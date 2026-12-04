package com.fitsync.notification.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** The person a notification is for: the id of an Identity user account (no foreign key across modules). */
public record UserId(UUID value) implements ValueObject {

    public UserId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
