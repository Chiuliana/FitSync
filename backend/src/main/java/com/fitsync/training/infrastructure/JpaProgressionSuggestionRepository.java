package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.NextTarget;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionId;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSessionId;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adapter: implements the domain's {@link ProgressionSuggestionRepository} port with JPA and PostgreSQL (FR-09). */
@Component
class JpaProgressionSuggestionRepository implements ProgressionSuggestionRepository {

    private final ProgressionSuggestionJpaRepository jpa;

    JpaProgressionSuggestionRepository(ProgressionSuggestionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProgressionSuggestion> findLatest(ClientId client, ExerciseId exercise) {
        return jpa.findFirstByClientIdAndExerciseIdOrderByCreatedAtDesc(client.value(), exercise.value())
                .map(JpaProgressionSuggestionRepository::toDomain);
    }

    /**
     * Writes the row at once ({@code saveAndFlush}), not at the end of the transaction. Hibernate would otherwise run
     * all inserts before all updates, so the new PROPOSED suggestion would be inserted while the old one is still
     * PROPOSED, and the unique index {@code ux_progression_suggestion_proposed} would refuse it.
     */
    @Override
    @Transactional
    public void save(ProgressionSuggestion suggestion) {
        var target = suggestion.target();
        jpa.saveAndFlush(new ProgressionSuggestionJpaEntity(suggestion.id().value(), suggestion.clientId().value(),
                suggestion.exerciseId().value(), target.weight().kg(), target.reps().value(), target.reason().name(),
                suggestion.status().name(), suggestion.basedOn().value(), suggestion.createdAt()));
    }

    private static ProgressionSuggestion toDomain(ProgressionSuggestionJpaEntity entity) {
        var target = new NextTarget(new Weight(entity.getWeightKg()), Reps.of(entity.getTargetReps()),
                ProgressionReason.valueOf(entity.getReason()));
        return ProgressionSuggestion.reconstitute(new ProgressionSuggestionId(entity.getId()),
                new ClientId(entity.getClientId()), new ExerciseId(entity.getExerciseId()), target,
                new WorkoutSessionId(entity.getSessionId()), entity.getCreatedAt(),
                SuggestionStatus.valueOf(entity.getStatus()));
    }
}
