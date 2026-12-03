package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.PlanTemplateId;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;

/**
 * Reads a coach's plan templates (FR-16). A coach sees only their own: another coach's template gets the same
 * answer as one that does not exist (NFR-02), so its existence is not revealed.
 */
public final class GetPlanTemplateHandler {

    private final PlanTemplateRepository templates;

    public GetPlanTemplateHandler(PlanTemplateRepository templates) {
        this.templates = templates;
    }

    public Result<PlanTemplateView> handle(GetPlanTemplateQuery query) {
        var coach = new CoachId(query.coachId());
        return templates.findById(new PlanTemplateId(query.templateId()))
                .filter(template -> template.isOwnedBy(coach) && !template.isCopy())   // a client's copy is not a template
                .map(template -> Result.success(PlanTemplateView.of(template)))
                .orElseGet(() -> Result.failure(CoachingErrors.TEMPLATE_NOT_FOUND));
    }

    public List<PlanTemplateSummary> list(UUID coachId) {
        return templates.findByOwner(new CoachId(coachId)).stream().map(PlanTemplateSummary::of).toList();
    }
}
