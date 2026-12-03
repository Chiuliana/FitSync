package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain event: a coach assigned a plan to a client (FR-17; specification, section 4: Coaching publishes
 * {@code PlanAssigned}). Handed to the {@code DomainEventDispatcher} (Observer, pattern 11). No module reacts yet; the
 * {@code coaching.contracts} copy is added when Notification ("new plan", FR-24, week 7) needs it (ADR 0004).
 *
 * @param templateCopyId the client's own copy of the plan
 */
public record PlanAssigned(PlanAssignmentId assignmentId, CoachId coachId, ClientId clientId,
                           PlanTemplateId templateCopyId, LocalDate startDate, Instant occurredOn)
        implements DomainEvent {

    public PlanAssigned {
        Objects.requireNonNull(assignmentId, "assignmentId must not be null");
        Objects.requireNonNull(coachId, "coachId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(templateCopyId, "templateCopyId must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
