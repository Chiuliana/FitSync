package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-05: completing a workout ends it and records the {@link WorkoutCompleted} event that starts FR-09. */
class WorkoutSessionCompletionTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");
    private static final Instant FINISHED = STARTED.plusSeconds(3600);
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId PLANK = new ExerciseId(UUID.randomUUID());

    @Test
    void completingRecordsTheEventWithTheTrainedExercisesInOrder() {
        var session = WorkoutSession.builder(CLIENT, STARTED)
                .exercise(SQUAT).warmupSet(Reps.of(10), Weight.of("60")).workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
                .exercise(PLANK).warmupSet(Reps.of(1), Weight.of("0"))            // warm-up only: left out
                .exercise(BENCH).workingSet(Reps.of(8), Weight.of("70"), Rpe.of("8"))
                .exercise(SQUAT).workingSet(Reps.of(3), Weight.of("110"), Rpe.of("9")) // done again: no repeat
                .build();

        var event = session.complete(FINISHED).orElseThrow();

        assertThat(event).isEqualTo(new WorkoutCompleted(session.id(), CLIENT, java.util.List.of(SQUAT, BENCH), FINISHED));
        assertThat(session.isCompleted()).isTrue();
        assertThat(session.completedAt()).contains(FINISHED);
        assertThat(session.pullDomainEvents()).containsExactly(event);
        assertThat(session.pullDomainEvents()).isEmpty();   // published only once
    }

    @Test
    void aCompletedWorkoutCannotBeCompletedAgainOrChanged() {
        var session = WorkoutSession.builder(CLIENT, STARTED)
                .exercise(SQUAT).workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8")).build();
        session.complete(FINISHED);
        session.pullDomainEvents();

        assertThat(session.complete(FINISHED.plusSeconds(60))).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(session.addExercise(BENCH)).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(session.pullDomainEvents()).isEmpty();
        assertThat(session.completedAt()).contains(FINISHED);
    }

    @Test
    void aWorkoutWithoutAWorkingSetCannotBeCompleted() {
        var empty = WorkoutSession.builder(CLIENT, STARTED).exercise(SQUAT).build();
        var warmupsOnly = WorkoutSession.builder(CLIENT, STARTED)
                .exercise(SQUAT).warmupSet(Reps.of(10), Weight.of("60")).build();

        assertThat(empty.complete(FINISHED)).isEqualTo(Result.failure(TrainingErrors.WORKOUT_HAS_NO_WORKING_SET));
        assertThat(warmupsOnly.complete(FINISHED)).isEqualTo(Result.failure(TrainingErrors.WORKOUT_HAS_NO_WORKING_SET));
        assertThat(empty.isCompleted()).isFalse();
        assertThat(empty.pullDomainEvents()).isEmpty();
    }

    @Test
    void completingEmptiesTheUndoHistory() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();
        var squat = session.addExercise(SQUAT).orElseThrow();
        session.addSet(squat, SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8")));
        session.addSet(squat, SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("9")));
        session.undo();

        session.complete(FINISHED);

        assertThat(session.history().done()).isEmpty();
        assertThat(session.history().undone()).isEmpty();
        assertThat(session.canUndo()).isFalse();
    }

    @Test
    void aWorkoutCannotBeCompletedBeforeItStarted() {
        var session = WorkoutSession.builder(CLIENT, STARTED)
                .exercise(SQUAT).workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8")).build();

        assertThatThrownBy(() -> session.complete(STARTED.minusSeconds(1))).isInstanceOf(IllegalArgumentException.class);
        assertThat(session.isCompleted()).isFalse();
    }
}
