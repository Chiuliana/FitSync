package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.PlanAssignmentRepository;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The plan a client follows now: their own copy, as personalised by the coach (FR-17). */
public final class GetMyPlanHandler {

    private final PlanAssignmentRepository assignments;
    private final PlanTemplateRepository templates;

    public GetMyPlanHandler(PlanAssignmentRepository assignments, PlanTemplateRepository templates) {
        this.assignments = assignments;
        this.templates = templates;
    }

    public Result<PlanAssignmentView> handle(UUID clientId) {
        return assignments.findActiveByClient(new ClientId(clientId))
                .flatMap(assignment -> templates.findById(assignment.templateCopyId())
                        .map(copy -> PlanAssignmentView.of(assignment, copy)))
                .map(Result::success)
                .orElseGet(() -> Result.failure(CoachingErrors.PLAN_NOT_ASSIGNED));
    }
}
