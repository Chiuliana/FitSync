package com.fitsync.coaching.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code coaching.coach_client}; used only by {@link JpaCoachClientRepository}. */
interface CoachClientJpaRepository extends JpaRepository<CoachClientJpaEntity, UUID> {

    List<CoachClientJpaEntity> findByCoachIdOrderByInvitedAtDesc(UUID coachId);

    List<CoachClientJpaEntity> findByClientIdOrderByInvitedAtDesc(UUID clientId);

    Optional<CoachClientJpaEntity> findByCoachIdAndClientIdAndStatusIn(UUID coachId, UUID clientId,
                                                                       Collection<String> statuses);

    Optional<CoachClientJpaEntity> findByClientIdAndStatus(UUID clientId, String status);
}
