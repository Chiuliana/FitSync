package com.fitsync.nutrition.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code nutrition.water_entry}; used only by {@link JpaWaterEntryRepository}. */
interface WaterEntryJpaRepository extends JpaRepository<WaterEntryJpaEntity, UUID> {

    List<WaterEntryJpaEntity> findByOwnerIdAndLogDateOrderByLoggedAtAsc(UUID ownerId, LocalDate logDate);

    List<WaterEntryJpaEntity> findByOwnerIdAndLogDateBetweenOrderByLoggedAtAsc(UUID ownerId, LocalDate from, LocalDate to);
}
