package com.fitsync.sharedkernel;

import java.util.Objects;

/**
 * An expected business failure (e.g. "set.weight.negative", "challenge.not-active").
 * <p>
 * The {@code code} is stable and machine-readable (the web layer maps it to an HTTP status and the
 * frontend can translate it); the {@code message} is a human-readable explanation in English.
 */
public record DomainError(String code, String message) {

    public DomainError {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }
}
