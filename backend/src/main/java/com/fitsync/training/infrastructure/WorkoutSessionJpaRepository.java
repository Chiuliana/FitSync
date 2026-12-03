package com.fitsync.training.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface WorkoutSessionJpaRepository extends JpaRepository<WorkoutSessionJpaEntity, UUID> {

    /**
     * {@code SELECT ... FOR UPDATE}: PostgreSQL locks the session row until the transaction ends, so a second change
     * to the same session waits and then reads the session as the first change saved it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM WorkoutSessionJpaEntity s WHERE s.id = :id")
    Optional<WorkoutSessionJpaEntity> findByIdForUpdate(@Param("id") UUID id);

    /** The client's completed sessions that contain the exercise, the most recently completed first (FR-08). */
    @Query("""
            SELECT s FROM WorkoutSessionJpaEntity s
            WHERE s.clientId = :clientId AND s.completedAt IS NOT NULL
              AND EXISTS (SELECT 1 FROM SessionExerciseJpaEntity e WHERE e.session = s AND e.exerciseId = :exerciseId)
            ORDER BY s.completedAt DESC""")
    List<WorkoutSessionJpaEntity> findCompletedWithExercise(@Param("clientId") UUID clientId,
                                                            @Param("exerciseId") UUID exerciseId, Limit limit);

    /** The client's sessions completed at or after {@code since}, the most recently completed first (FR-18). */
    List<WorkoutSessionJpaEntity> findByClientIdAndCompletedAtGreaterThanEqualOrderByCompletedAtDesc(UUID clientId,
                                                                                                    Instant since);
}
