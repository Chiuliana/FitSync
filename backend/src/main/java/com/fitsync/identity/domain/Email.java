package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An email address, stored trimmed and in lowercase so that "Ana@Example.com" and "ana@example.com"
 * are the same account.
 * <p>
 * Use {@link #parse(String)} for user input (it returns a failure instead of throwing);
 * the constructor is for trusted data, such as values loaded from the database.
 */
public record Email(String value) implements ValueObject {

    /** Deliberately simple: something@something.something, no spaces. Real validation is the confirmation email. */
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAX_LENGTH = 254;

    public Email {
        Objects.requireNonNull(value, "value must not be null");
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!isValid(value)) {
            throw new IllegalArgumentException("Invalid email: " + value);
        }
    }

    public static Result<Email> parse(String raw) {
        if (raw == null || !isValid(raw.trim())) {
            return Result.failure(IdentityErrors.EMAIL_INVALID);
        }
        return Result.success(new Email(raw));
    }

    private static boolean isValid(String candidate) {
        return candidate.length() <= MAX_LENGTH && FORMAT.matcher(candidate).matches();
    }

    @Override
    public String toString() {
        return value;
    }
}
