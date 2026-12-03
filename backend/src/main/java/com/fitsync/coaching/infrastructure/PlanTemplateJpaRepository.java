package com.fitsync.coaching.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code coaching.plan_template}; used only by {@link JpaPlanTemplateRepository}. */
interface PlanTemplateJpaRepository extends JpaRepository<PlanTemplateJpaEntity, UUID> {

    List<PlanTemplateJpaEntity> findByOwnerIdAndCopiedFromIsNullOrderByNameAsc(UUID ownerId);
}
