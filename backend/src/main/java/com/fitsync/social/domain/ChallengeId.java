package com.fitsync.social.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a challenge (FR-22). */
public record ChallengeId(UUID value) implements ValueObject {

    public ChallengeId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static ChallengeId newId() {
        return new ChallengeId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
