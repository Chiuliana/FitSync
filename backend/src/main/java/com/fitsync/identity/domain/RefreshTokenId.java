package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identity of one refresh token (one row), not the secret the client holds. */
public record RefreshTokenId(UUID value) implements ValueObject {

    public RefreshTokenId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static RefreshTokenId newId() {
        return new RefreshTokenId(UUID.randomUUID());
    }
}
