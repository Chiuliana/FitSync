package com.fitsync.coaching.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a coach assigned a plan to a client (FR-17), for other modules (ADR 0004): the public copy of
 * Coaching's domain event, JDK types only. First reader: Notification ("new plan", FR-24).
 */
public record PlanAssigned(UUID assignmentId, UUID coachId, UUID clientId, LocalDate startDate, Instant occurredOn)
        implements DomainEvent {

    public PlanAssigned {
        Objects.requireNonNull(assignmentId, "assignmentId must not be null");
        Objects.requireNonNull(coachId, "coachId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
