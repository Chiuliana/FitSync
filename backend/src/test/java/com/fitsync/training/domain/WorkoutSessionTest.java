package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorkoutSessionTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());

    private final SetEntry fiveAtHundred = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));

    @Test
    void addsAnExerciseAndThenASetToIt() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();

        var exerciseId = session.addExercise(SQUAT).orElseThrow();
        var setId = session.addSet(exerciseId, fiveAtHundred).orElseThrow();

        assertThat(setId).isEqualTo(fiveAtHundred.id());
        assertThat(session.findExercise(exerciseId)).hasValueSatisfying(exercise -> {
            assertThat(exercise.exerciseId()).isEqualTo(SQUAT);
            assertThat(exercise.sets()).containsExactly(fiveAtHundred);
        });
    }

    @Test
    void aSetForAnExerciseThatIsNotInTheSessionIsRefused() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();

        var result = session.addSet(SessionExerciseId.newId(), fiveAtHundred);

        assertThat(result).isEqualTo(Result.failure(TrainingErrors.SESSION_EXERCISE_NOT_FOUND));
    }

    @Test
    void aCompletedSessionCannotChange() {
        var exerciseId = SessionExerciseId.newId();
        var session = WorkoutSession.builder(CLIENT, STARTED)
                .completedAt(STARTED.plusSeconds(3600))
                .exercise(exerciseId, SQUAT)
                .build();

        assertThat(session.addExercise(SQUAT)).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(session.addSet(exerciseId, fiveAtHundred))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(session.exercises().getFirst().sets()).isEmpty();
    }

    @Test
    void theSameSetCannotBeAddedTwice() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();
        var exerciseId = session.addExercise(SQUAT).orElseThrow();
        session.addSet(exerciseId, fiveAtHundred);

        assertThatThrownBy(() -> session.addSet(exerciseId, fiveAtHundred))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSetIdIsUniqueInTheWholeSessionNotOnlyInItsExercise() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();
        var squat = session.addExercise(SQUAT).orElseThrow();
        var secondExercise = session.addExercise(new ExerciseId(UUID.randomUUID())).orElseThrow();
        session.addSet(squat, fiveAtHundred);

        assertThatThrownBy(() -> session.addSet(secondExercise, fiveAtHundred))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WorkoutSession.builder(CLIENT, STARTED)
                .exercise(SQUAT).set(fiveAtHundred)
                .exercise(new ExerciseId(UUID.randomUUID())).set(fiveAtHundred)
                .build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theListsHandedOutAreReadOnlyCopies() {
        var session = WorkoutSession.builder(CLIENT, STARTED).exercise(SQUAT).build();

        assertThatThrownBy(() -> session.exercises().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> session.exercises().getFirst().sets().add(fiveAtHundred))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
