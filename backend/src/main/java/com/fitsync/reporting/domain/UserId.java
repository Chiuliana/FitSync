package com.fitsync.reporting.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** A user as Reporting knows them: Identity's id. A report is about a client and asked for by a viewer. */
public record UserId(UUID value) implements ValueObject {

    public UserId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
