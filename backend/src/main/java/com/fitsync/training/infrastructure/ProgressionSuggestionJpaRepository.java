package com.fitsync.training.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProgressionSuggestionJpaRepository extends JpaRepository<ProgressionSuggestionJpaEntity, UUID> {

    Optional<ProgressionSuggestionJpaEntity> findFirstByClientIdAndExerciseIdOrderByCreatedAtDesc(UUID clientId,
                                                                                                 UUID exerciseId);

    /** {@code SELECT ... FOR UPDATE}, like the one below: PostgreSQL locks the row until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s FROM ProgressionSuggestionJpaEntity s
            WHERE s.clientId = :client AND s.exerciseId = :exercise
            ORDER BY s.createdAt DESC""")
    Optional<ProgressionSuggestionJpaEntity> findLatestForUpdate(@Param("client") UUID client,
                                                                 @Param("exercise") UUID exercise, Limit limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ProgressionSuggestionJpaEntity s WHERE s.id = :id")
    Optional<ProgressionSuggestionJpaEntity> findByIdForUpdate(@Param("id") UUID id);

    List<ProgressionSuggestionJpaEntity> findByClientIdInAndStatusOrderByCreatedAtAsc(Collection<UUID> clientIds,
                                                                                     String status);
}
