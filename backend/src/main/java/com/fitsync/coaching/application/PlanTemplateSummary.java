package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.PlanTemplate;
import java.time.Instant;
import java.util.UUID;

/** One line of the coach's template list (FR-16). */
public record PlanTemplateSummary(UUID id, String name, Instant createdAt, int weeks) {

    public static PlanTemplateSummary of(PlanTemplate template) {
        return new PlanTemplateSummary(template.id().value(), template.name(), template.createdAt(),
                template.weeks().size());
    }
}
