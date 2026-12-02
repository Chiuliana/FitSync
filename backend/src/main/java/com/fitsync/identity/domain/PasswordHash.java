package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;

/**
 * The one-way hash of a password, produced by a {@link PasswordHasher}. The domain stores and compares it
 * through the hasher but never knows how it was computed. Hidden in {@link #toString()} as well.
 */
public record PasswordHash(String value) implements ValueObject {

    public PasswordHash {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return "PasswordHash[******]";
    }
}
