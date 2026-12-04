package com.fitsync.notification.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a notification (FR-24). */
public record NotificationId(UUID value) implements ValueObject {

    public NotificationId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static NotificationId newId() {
        return new NotificationId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
