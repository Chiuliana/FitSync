package com.fitsync.identity.contracts;

import com.fitsync.sharedkernel.PublicEvent;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: an administrator gave an account another role (FR-29), for other modules (ADR 0004). First reader:
 * Coaching, where somebody who is no longer a coach coaches nobody.
 *
 * @param role the new role: {@code CLIENT}, {@code COACH} or {@code ADMIN}
 */
public record RoleChanged(UUID userId, String role, Instant occurredOn) implements PublicEvent {

    public RoleChanged {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
