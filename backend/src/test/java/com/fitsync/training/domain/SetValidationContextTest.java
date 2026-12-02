package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** What the set validation rules compare a set with: for a new set all logged sets, for an edit all but itself. */
class SetValidationContextTest {

    private static final Exercise SQUAT = Exercise.of(new ExerciseId(UUID.randomUUID()), "Back Squat",
            MuscleGroup.QUADRICEPS, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));

    private final SetEntry warmup = SetEntry.warmup(Reps.of(10), Weight.of("60"));
    private final SetEntry working = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));

    private SessionExercise squatWithTwoSets() {
        var session = WorkoutSession.builder(new ClientId(UUID.randomUUID()), Instant.parse("2026-12-02T17:00:00Z"))
                .exercise(SQUAT.id()).set(warmup).set(working)
                .build();
        return session.exercises().getFirst();
    }

    @Test
    void aNewSetIsComparedWithAllTheSetsAlreadyLogged() {
        var context = SetValidationContext.forNewSet(SQUAT, squatWithTwoSets());

        assertThat(context.otherSets()).containsExactly(warmup, working);
    }

    @Test
    void anEditedSetIsNotComparedWithItsOwnOldVersion() {
        var context = SetValidationContext.forEditedSet(SQUAT, squatWithTwoSets(), working.id());

        assertThat(context.otherSets()).containsExactly(warmup);
    }

    @Test
    void theCatalogueExerciseMustBeTheOneOfTheSessionExercise() {
        var other = Exercise.of(new ExerciseId(UUID.randomUUID()), "Leg Press", MuscleGroup.QUADRICEPS,
                Equipment.MACHINE, ExerciseType.COMPOUND, Weight.of("5"));

        assertThatThrownBy(() -> SetValidationContext.forEditedSet(other, squatWithTwoSets(), working.id()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
