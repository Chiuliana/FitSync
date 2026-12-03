package com.fitsync.training.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProgressionSuggestionJpaRepository extends JpaRepository<ProgressionSuggestionJpaEntity, UUID> {

    Optional<ProgressionSuggestionJpaEntity> findFirstByClientIdAndExerciseIdOrderByCreatedAtDesc(UUID clientId,
                                                                                                 UUID exerciseId);
}
