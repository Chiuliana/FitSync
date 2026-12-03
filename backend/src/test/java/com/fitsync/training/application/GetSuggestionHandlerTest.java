package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryProgressionSuggestionRepository;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.NextTarget;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSessionId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-09: reading the client's current suggestion on an exercise. */
class GetSuggestionHandlerTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    private static final Instant AT = Instant.parse("2026-12-03T18:00:00Z");

    private final InMemoryProgressionSuggestionRepository suggestions = new InMemoryProgressionSuggestionRepository();
    private final GetSuggestionHandler handler =
            new GetSuggestionHandler(suggestions, new InMemoryExerciseRepository(BENCH));

    @Test
    void returnsTheNewestSuggestion() {
        var older = ProgressionSuggestion.propose(new ClientId(ANA), BENCH.id(),
                new NextTarget(Weight.of("100"), Reps.of(5), ProgressionReason.HOLD), WorkoutSessionId.newId(), AT);
        older.supersede();
        suggestions.save(older);
        var workout = WorkoutSessionId.newId();
        var newest = ProgressionSuggestion.propose(new ClientId(ANA), BENCH.id(),
                new NextTarget(Weight.of("102.5"), Reps.of(5), ProgressionReason.INCREASE), workout,
                AT.plusSeconds(3600));
        suggestions.save(newest);

        var view = handler.handle(new GetSuggestionQuery(ANA, BENCH.id().value())).orElseThrow();

        assertThat(view).isEqualTo(new SuggestionView(newest.id().value(), ANA, BENCH.id().value(),
                new BigDecimal("102.50"), 5, "INCREASE", "PROPOSED", workout.value(), AT.plusSeconds(3600),
                new BigDecimal("102.50"), 5, null));
    }

    @Test
    void anExerciseNeverCompletedHasNoSuggestionYet() {
        assertThat(handler.handle(new GetSuggestionQuery(ANA, BENCH.id().value())))
                .isEqualTo(Result.failure(TrainingErrors.SUGGESTION_NOT_FOUND));
    }

    @Test
    void anUnknownExerciseIsReported() {
        assertThat(handler.handle(new GetSuggestionQuery(ANA, UUID.randomUUID())))
                .isEqualTo(Result.failure(TrainingErrors.EXERCISE_NOT_FOUND));
        assertThat(handler.handle(new GetSuggestionQuery(ANA, null)))
                .isEqualTo(Result.failure(TrainingErrors.EXERCISE_NOT_FOUND));
    }
}
