package com.fitsync.training.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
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
}
