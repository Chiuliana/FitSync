package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.time.Instant;
import java.util.Objects;

/** A signed, short-lived proof of identity (a JWT in production, NFR-01). Hidden in {@link #toString()}. */
public record AccessToken(String value, Instant expiresAt) implements ValueObject {

    public AccessToken {
        Objects.requireNonNull(value, "value must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
    }

    @Override
    public String toString() {
        return "AccessToken[******, expiresAt=" + expiresAt + "]";
    }
}
