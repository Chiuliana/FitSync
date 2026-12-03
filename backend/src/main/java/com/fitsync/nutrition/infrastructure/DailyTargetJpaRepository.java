package com.fitsync.nutrition.infrastructure;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code nutrition.daily_target}; used only by {@link JpaDailyTargetRepository}. */
interface DailyTargetJpaRepository extends JpaRepository<DailyTargetJpaEntity, UUID> {
}
