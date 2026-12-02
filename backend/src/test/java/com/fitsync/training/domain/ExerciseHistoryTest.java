package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-08: a client's history on one exercise, built from their completed workouts. */
class ExerciseHistoryTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant MONDAY = Instant.parse("2026-11-30T18:00:00Z");
    private static final Instant THURSDAY = MONDAY.plusSeconds(3 * 24 * 3600);
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());

    private final SetEntry warmup = SetEntry.warmup(Reps.of(10), Weight.of("60"));
    private final SetEntry topSet = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));
    private final SetEntry backOff = SetEntry.working(Reps.of(8), Weight.of("90"), Rpe.of("8"));

    @Test
    void keepsOnlyTheSetsOfTheExerciseInTheOrderOfTheWorkouts() {
        var thursday = WorkoutSession.builder(CLIENT, THURSDAY).completedAt(THURSDAY.plusSeconds(3600))
                .exercise(SQUAT).set(warmup).set(topSet)
                .exercise(BENCH).workingSet(Reps.of(8), Weight.of("70"), Rpe.of("8"))
                .build();
        var monday = WorkoutSession.builder(CLIENT, MONDAY).completedAt(MONDAY.plusSeconds(3600))
                .exercise(SQUAT).workingSet(Reps.of(5), Weight.of("97.5"), Rpe.of("8"))
                .build();

        var history = ExerciseHistory.of(SQUAT, List.of(thursday, monday));

        assertThat(history.performances()).extracting(ExercisePerformance::sessionId)
                .containsExactly(thursday.id(), monday.id());
        var latest = history.performances().getFirst();
        assertThat(latest.completedAt()).isEqualTo(THURSDAY.plusSeconds(3600));
        assertThat(latest.sets()).containsExactly(warmup, topSet);
        assertThat(latest.workingSets()).containsExactly(topSet);
        assertThat(latest.heaviestWorkingWeight()).contains(Weight.of("100"));
    }

    @Test
    void anExerciseDoneTwiceInOneWorkoutIsOnePerformance() {
        var session = WorkoutSession.builder(CLIENT, MONDAY).completedAt(MONDAY.plusSeconds(3600))
                .exercise(SQUAT).set(topSet)
                .exercise(BENCH).workingSet(Reps.of(8), Weight.of("70"), Rpe.of("8"))
                .exercise(SQUAT).set(backOff)
                .build();

        var history = ExerciseHistory.of(SQUAT, List.of(session));

        assertThat(history.performances()).singleElement()
                .satisfies(performance -> assertThat(performance.sets()).containsExactly(topSet, backOff));
        assertThat(session.heaviestWorkingWeight(SQUAT)).contains(Weight.of("100"));
        assertThat(session.heaviestWorkingWeight(new ExerciseId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void noWorkoutsMeansAnEmptyHistory() {
        assertThat(ExerciseHistory.of(SQUAT, List.of()).isEmpty()).isTrue();
    }

    @Test
    void aWorkoutInProgressOrWithoutTheExerciseIsNotHistory() {
        var inProgress = WorkoutSession.builder(CLIENT, MONDAY).exercise(SQUAT).set(topSet).build();
        var benchOnly = WorkoutSession.builder(CLIENT, MONDAY).completedAt(MONDAY.plusSeconds(3600))
                .exercise(BENCH).workingSet(Reps.of(8), Weight.of("70"), Rpe.of("8")).build();

        assertThatThrownBy(() -> ExerciseHistory.of(SQUAT, List.of(inProgress)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExerciseHistory.of(SQUAT, List.of(benchOnly)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aPerformanceWithOnlyWarmupsHasNoHeaviestWorkingWeight() {
        var performance = new ExercisePerformance(WorkoutSessionId.newId(), MONDAY, List.of(warmup));

        assertThat(performance.heaviestWorkingWeight()).isEmpty();
    }
}
