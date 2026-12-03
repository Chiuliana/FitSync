package com.fitsync.coaching.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code coaching.plan_assignment}; used only by {@link JpaPlanAssignmentRepository}. */
interface PlanAssignmentJpaRepository extends JpaRepository<PlanAssignmentJpaEntity, UUID> {

    Optional<PlanAssignmentJpaEntity> findByClientIdAndStatus(UUID clientId, String status);
}
