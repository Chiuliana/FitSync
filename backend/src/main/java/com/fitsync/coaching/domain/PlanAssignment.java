package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A plan assigned to a client (FR-17; specification, section 9: PlanAssignment, with the id of the client's own copy
 * of the template). A client follows one plan at a time: a new assignment replaces the previous one.
 */
public final class PlanAssignment extends AggregateRoot<PlanAssignmentId> {

    /** How far ahead a plan may be scheduled. */
    public static final int MAX_DAYS_AHEAD = 90;

    private final CoachId coachId;
    private final ClientId clientId;
    private final PlanTemplateId templateCopyId;
    private final LocalDate startDate;
    private final Instant assignedAt;
    private AssignmentStatus status;

    private PlanAssignment(PlanAssignmentId id, CoachId coachId, ClientId clientId, PlanTemplateId templateCopyId,
                           LocalDate startDate, Instant assignedAt, AssignmentStatus status) {
        super(id);
        this.coachId = Objects.requireNonNull(coachId, "coachId must not be null");
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.templateCopyId = Objects.requireNonNull(templateCopyId, "templateCopyId must not be null");
        this.startDate = Objects.requireNonNull(startDate, "startDate must not be null");
        this.assignedAt = Objects.requireNonNull(assignedAt, "assignedAt must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    /**
     * Assigns the client's copy of a plan, starting on {@code startDate}: not before yesterday (the client's day may
     * still be yesterday on the server) and at most {@value #MAX_DAYS_AHEAD} days ahead. Records
     * {@link PlanAssigned}.
     */
    public static Result<PlanAssignment> assign(PlanAssignmentId id, CoachId coach, ClientId client,
                                                PlanTemplate copy, LocalDate startDate, LocalDate today,
                                                Instant now) {
        if (!copy.isCopy() || !copy.isOwnedBy(coach)) {
            throw new IllegalArgumentException("A client is assigned the coach's copy of a template");
        }
        if (startDate.isBefore(today.minusDays(1)) || startDate.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            return Result.failure(CoachingErrors.START_DATE_INVALID);
        }
        var assignment = new PlanAssignment(id, coach, client, copy.id(), startDate, now, AssignmentStatus.ACTIVE);
        assignment.registerEvent(new PlanAssigned(id, coach, client, copy.id(), startDate, now));
        return Result.success(assignment);
    }

    public static PlanAssignment reconstitute(PlanAssignmentId id, CoachId coach, ClientId client,
                                              PlanTemplateId templateCopyId, LocalDate startDate, Instant assignedAt,
                                              AssignmentStatus status) {
        return new PlanAssignment(id, coach, client, templateCopyId, startDate, assignedAt, status);
    }

    /** A newer plan takes this one's place. */
    public void replace() {
        status = AssignmentStatus.REPLACED;
    }

    public boolean isActive() {
        return status == AssignmentStatus.ACTIVE;
    }

    public CoachId coachId() {
        return coachId;
    }

    public ClientId clientId() {
        return clientId;
    }

    public PlanTemplateId templateCopyId() {
        return templateCopyId;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public Instant assignedAt() {
        return assignedAt;
    }

    public AssignmentStatus status() {
        return status;
    }
}
