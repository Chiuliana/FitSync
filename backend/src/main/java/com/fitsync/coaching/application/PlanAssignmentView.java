package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.PlanAssignment;
import com.fitsync.coaching.domain.PlanTemplate;
import com.fitsync.coaching.domain.PlanTemplateId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A plan assignment as the API shows it, with the client's own copy of the plan (FR-17). */
public record PlanAssignmentView(UUID id, UUID coachId, UUID clientId, UUID templateId, LocalDate startDate,
                                 Instant assignedAt, String status, PlanTemplateView plan) {

    static PlanAssignmentView of(PlanAssignment assignment, PlanTemplate copy) {
        return new PlanAssignmentView(assignment.id().value(), assignment.coachId().value(),
                assignment.clientId().value(), copy.copiedFrom().map(PlanTemplateId::value).orElse(null),
                assignment.startDate(), assignment.assignedAt(), assignment.status().name(),
                PlanTemplateView.of(copy));
    }
}
