package com.fitsync.nutrition.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@code nutrition.meal_entry}; used only by {@link JpaMealEntryRepository}. */
interface MealEntryJpaRepository extends JpaRepository<MealEntryJpaEntity, UUID> {

    List<MealEntryJpaEntity> findByOwnerIdAndLogDateOrderByLoggedAtAsc(UUID ownerId, LocalDate logDate);

    List<MealEntryJpaEntity> findByOwnerIdAndLogDateBetweenOrderByLoggedAtAsc(UUID ownerId, LocalDate from, LocalDate to);
}
