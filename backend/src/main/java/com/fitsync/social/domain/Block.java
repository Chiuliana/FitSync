package com.fitsync.social.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One client blocking another (FR-19). While it lasts, the two are strangers to each other: their friendship ends,
 * neither can send the other a friend request, and the privacy Proxy shows each of them only what strangers see.
 */
public record Block(UserId blocker, UserId blocked, Instant blockedAt) {

    public Block {
        Objects.requireNonNull(blocker, "blocker must not be null");
        Objects.requireNonNull(blocked, "blocked must not be null");
        Objects.requireNonNull(blockedAt, "blockedAt must not be null");
        if (blocker.equals(blocked)) {
            throw new IllegalArgumentException("Nobody can block themselves");
        }
    }
}
