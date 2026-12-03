package com.fitsync.coaching.domain;

import java.util.List;
import java.util.Optional;

/** Port: where plan templates are kept (FR-16). Implemented in {@code coaching.infrastructure}. */
public interface PlanTemplateRepository {

    void add(PlanTemplate template);

    Optional<PlanTemplate> findById(PlanTemplateId id);

    /** The coach's own templates, by name: clients' copies are not listed. */
    List<PlanTemplate> findByOwner(CoachId owner);
}
