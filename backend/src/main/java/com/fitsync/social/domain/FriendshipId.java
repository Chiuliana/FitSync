package com.fitsync.social.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** Identifies a friendship (a friend request and its answer). */
public record FriendshipId(UUID value) implements ValueObject {

    public FriendshipId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static FriendshipId newId() {
        return new FriendshipId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
