package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.application.TrainingFakes.RecordingEventDispatcher;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.SetValidationChain;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutCompleted;
import com.fitsync.training.domain.WorkoutSessionId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-05: completing a workout saves it as completed and publishes {@link WorkoutCompleted} (Observer, pattern 11). */
class CompleteWorkoutHandlerTest {

    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");
    private static final Instant NOW = STARTED.plusSeconds(3600);
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryExerciseRepository exercises = new InMemoryExerciseRepository(BENCH);
    private final RecordingEventDispatcher events = new RecordingEventDispatcher();
    private final CompleteWorkoutHandler complete =
            new CompleteWorkoutHandler(sessions, events, Clock.fixed(NOW, ZoneOffset.UTC));
    private final UUID ana = UUID.randomUUID();

    private UUID workoutId;
    private UUID bench;

    @BeforeEach
    void setUp() {
        var start = new StartWorkoutHandler(sessions, Clock.fixed(STARTED, ZoneOffset.UTC));
        workoutId = start.handle(new StartWorkoutCommand(ana, null)).orElseThrow().id();
        bench = new AddExerciseHandler(sessions, exercises)
                .handle(new AddExerciseCommand(ana, workoutId, BENCH.id().value()))
                .orElseThrow().exercises().getFirst().id();
    }

    @Test
    void completesTheWorkoutNowSavesItAndPublishesTheEvent() {
        logWorkingSet();

        var workout = complete.handle(new CompleteWorkoutCommand(ana, workoutId)).orElseThrow();

        assertThat(workout.completedAt()).isEqualTo(NOW);
        assertThat(workout.canUndo()).isFalse();
        assertThat(sessions.saved.get(new WorkoutSessionId(workoutId)).isCompleted()).isTrue();
        assertThat(events.published).containsExactly(new WorkoutCompleted(new WorkoutSessionId(workoutId),
                new ClientId(ana), List.of(BENCH.id()), NOW));
    }

    @Test
    void aRefusedCompletionPublishesNothingAndSavesNothing() {
        int savesBefore = sessions.saves;

        assertThat(complete.handle(new CompleteWorkoutCommand(ana, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_HAS_NO_WORKING_SET));
        assertThat(events.published).isEmpty();
        assertThat(sessions.saves).isEqualTo(savesBefore);
    }

    @Test
    void completingTwiceIsAConflictAndPublishesOnlyOnce() {
        logWorkingSet();
        complete.handle(new CompleteWorkoutCommand(ana, workoutId));

        assertThat(complete.handle(new CompleteWorkoutCommand(ana, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(events.published).hasSize(1);
    }

    @Test
    void anotherClientCannotCompleteTheWorkout() {
        logWorkingSet();

        assertThat(complete.handle(new CompleteWorkoutCommand(UUID.randomUUID(), workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(events.published).isEmpty();
    }

    private void logWorkingSet() {
        new AddSetHandler(sessions, exercises, SetValidationChain.standard())
                .handle(new AddSetCommand(ana, workoutId, bench, 5, new BigDecimal("100"), new BigDecimal("8"), false))
                .orElseThrow();
    }
}
