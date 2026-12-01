package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * A plain-text password chosen by the user, valid by the password policy. It only lives during one request:
 * it is hashed immediately and never stored. {@link #toString()} hides it, so it can never leak into a log.
 */
public record Password(String value) implements ValueObject {

    public static final int MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes; a longer password would be silently cut, so it is rejected. */
    public static final int MAX_BYTES = 72;

    public Password {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static Result<Password> parse(String raw) {
        if (raw == null || raw.length() < MIN_LENGTH) {
            return Result.failure(IdentityErrors.PASSWORD_TOO_SHORT);
        }
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Result.failure(IdentityErrors.PASSWORD_TOO_LONG);
        }
        return Result.success(new Password(raw));
    }

    @Override
    public String toString() {
        return "Password[******]";
    }
}
