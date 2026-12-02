package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adapter: implements the domain's {@link WorkoutSessionRepository} port with JPA and PostgreSQL.
 * <p>
 * The exercises and sets are loaded lazily, so the mapping to the domain happens inside a transaction: reads open a
 * read-only one, and changes must already be inside the command's transaction (the {@code CommandDispatcher}'s),
 * which also keeps the {@code FOR UPDATE} lock until the session is saved.
 */
@Component
class JpaWorkoutSessionRepository implements WorkoutSessionRepository {

    private final WorkoutSessionJpaRepository jpa;

    JpaWorkoutSessionRepository(WorkoutSessionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkoutSession> findById(WorkoutSessionId id) {
        return jpa.findById(id.value()).map(WorkoutSessionMapper::toDomain);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<WorkoutSession> findForChange(WorkoutSessionId id) {
        return jpa.findByIdForUpdate(id.value()).map(WorkoutSessionMapper::toDomain);
    }

    /**
     * {@code save} merges the new database shape into the stored one: rows of new exercises and sets are inserted,
     * changed rows updated, and rows no longer in the session deleted ({@code orphanRemoval}).
     */
    @Override
    @Transactional
    public void save(WorkoutSession session) {
        jpa.save(WorkoutSessionMapper.toEntity(session));
    }
}
