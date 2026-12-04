package com.fitsync.training.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a client completed a workout (FR-05), for other modules (ADR 0004). It is the public copy of
 * Training's domain event of the same name, published by Training's {@code infrastructure} right after it, with JDK
 * types only, so a reader never sees Training's domain. First reader: Social, to count challenge workouts (FR-22).
 *
 * @param occurredOn when the workout was completed
 */
public record WorkoutCompleted(UUID sessionId, UUID clientId, Instant occurredOn) implements DomainEvent {

    public WorkoutCompleted {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
