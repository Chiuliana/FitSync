package com.fitsync.training.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Hand-built histories for the progression tests (specification, section 7: "unit tests cover each rule and each
 * strategy with hand-built histories"). A history reads like a training log, the newest workout first:
 * <pre>{@code
 * history(BENCH,
 *         workout("100", "8", 5, 5, 5),     // latest: 3 sets of 5 at 100 kg, RPE 8
 *         workout("100", "8", 5, 5, 5))     // the one before
 * }</pre>
 */
final class ProgressionFixtures {

    static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    static final Exercise SQUAT = Exercise.of(new ExerciseId(UUID.randomUUID()), "Back Squat",
            MuscleGroup.QUADRICEPS, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    static final Exercise CHEST_PRESS_MACHINE = Exercise.of(new ExerciseId(UUID.randomUUID()), "Chest Press Machine",
            MuscleGroup.CHEST, Equipment.MACHINE, ExerciseType.COMPOUND, Weight.of("5"));
    static final Exercise CABLE_FLY = Exercise.of(new ExerciseId(UUID.randomUUID()), "Cable Fly",
            MuscleGroup.CHEST, Equipment.CABLE, ExerciseType.ISOLATION, Weight.of("2.5"));

    private static final Instant LATEST = Instant.parse("2026-12-02T18:00:00Z");

    /** One workout: working sets with the same weight and RPE, one entry of {@code reps} per set. */
    static ExercisePerformance workout(String kg, String rpe, int... reps) {
        List<SetEntry> sets = Arrays.stream(reps)
                .mapToObj(r -> SetEntry.working(Reps.of(r), Weight.of(kg), Rpe.of(rpe)))
                .toList();
        return new ExercisePerformance(WorkoutSessionId.newId(), LATEST, sets);
    }

    /** One workout with the given sets, for mixed weights, RPEs or warm-ups. */
    static ExercisePerformance workout(SetEntry... sets) {
        return new ExercisePerformance(WorkoutSessionId.newId(), LATEST, List.of(sets));
    }

    /** The history of an exercise, the newest workout first; the dates go back three days per workout. */
    static ExerciseHistory history(Exercise exercise, ExercisePerformance... newestFirst) {
        List<ExercisePerformance> dated = new ArrayList<>();
        for (int i = 0; i < newestFirst.length; i++) {
            var p = newestFirst[i];
            dated.add(new ExercisePerformance(p.sessionId(), LATEST.minusSeconds(i * 3L * 86400), p.sets()));
        }
        return new ExerciseHistory(exercise.id(), dated);
    }

    static ProgressionContext context(Exercise exercise, ProgressionStrategy strategy,
                                      ExercisePerformance... newestFirst) {
        return new ProgressionContext(exercise, history(exercise, newestFirst), strategy);
    }

    static SetEntry set(int reps, String kg, String rpe) {
        return SetEntry.working(Reps.of(reps), Weight.of(kg), Rpe.of(rpe));
    }

    static NextTarget target(String kg, int reps, ProgressionReason reason) {
        return new NextTarget(Weight.of(kg), Reps.of(reps), reason);
    }

    private ProgressionFixtures() {
    }
}
