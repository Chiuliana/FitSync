package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;

/** An administrator gave the account another role (FR-29). */
public record RoleChanged(UserId userId, Role role, Instant occurredOn) implements DomainEvent {

    public RoleChanged {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
