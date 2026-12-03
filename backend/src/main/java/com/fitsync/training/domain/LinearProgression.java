package com.fitsync.training.domain;

import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.Set;

/**
 * Strategy: <b>linear progression</b>, for compound exercises and beginners (specification, section 7). The reps stay
 * the same and the weight goes up after each success: +2.5 kg for the upper body, +5 kg for the legs.
 * <p>
 * The specification also says that the step comes from the exercise. Both are kept: the increase is 2.5 or 5 kg,
 * rounded <b>up</b> to the exercise's step, so a machine with 5 kg plates goes up 5 kg even for the upper body, and the
 * suggested weight can always be loaded.
 * <p>
 * The target reps are the client's own: the most reps of a top set in the latest workout (5 in a 5 × 5).
 */
public final class LinearProgression implements ProgressionStrategy {

    static final Weight UPPER_BODY_INCREASE = Weight.of("2.5");
    static final Weight LOWER_BODY_INCREASE = Weight.of("5");

    private static final Set<MuscleGroup> LEGS =
            EnumSet.of(MuscleGroup.QUADRICEPS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES);

    @Override
    public RepRange repRange(ExerciseHistory history) {
        return RepRange.exactly(targetReps(history.latest()));
    }

    @Override
    public NextTarget increase(ProgressionContext context) {
        var exercise = context.exercise();
        var increase = (LEGS.contains(exercise.muscleGroup()) ? LOWER_BODY_INCREASE : UPPER_BODY_INCREASE)
                .roundedToSteps(exercise.weightStep(), RoundingMode.UP);
        return new NextTarget(context.lastWeight().plus(increase), Reps.of(context.repRange().min()),
                ProgressionReason.INCREASE);
    }

    private static int targetReps(ExercisePerformance performance) {
        return performance.topSets().stream().mapToInt(set -> set.reps().value()).max().orElseThrow();
    }
}
