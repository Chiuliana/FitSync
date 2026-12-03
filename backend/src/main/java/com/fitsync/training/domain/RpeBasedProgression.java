package com.fitsync.training.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Strategy: <b>RPE-based progression</b>, for advanced lifters (specification, section 7). The weight is adjusted so
 * that the top sets keep feeling like the target RPE (8): the easier they felt, the bigger the step up.
 * <p>
 * A common rule of thumb is that one RPE point is about one rep in reserve, about 4% of the weight. So the weight goes
 * up by 4% for each point the top sets were below RPE 8 on average, rounded up to the exercise's step, and always by
 * at least one step: the {@link IncreaseRule} has already decided that the client is ready to go up.
 * <p>
 * The target reps are the client's own, as in {@link LinearProgression}.
 */
public final class RpeBasedProgression implements ProgressionStrategy {

    static final BigDecimal TARGET_RPE = new BigDecimal("8");
    static final BigDecimal PER_RPE_POINT = new BigDecimal("0.04");

    @Override
    public RepRange repRange(ExerciseHistory history) {
        return RepRange.exactly(history.latest().topSets().stream()
                .mapToInt(set -> set.reps().value()).max().orElseThrow());
    }

    @Override
    public NextTarget increase(ProgressionContext context) {
        var last = context.lastWeight();
        var step = context.exercise().weightStep();
        var pointsBelowTarget = TARGET_RPE.subtract(context.history().latest().averageTopRpe()).max(BigDecimal.ZERO);
        var factor = BigDecimal.ONE.add(PER_RPE_POINT.multiply(pointsBelowTarget));
        var adjusted = last.timesInSteps(factor, step, RoundingMode.UP);
        var atLeastOneStep = last.plus(step);
        var weight = adjusted.compareTo(atLeastOneStep) < 0 ? atLeastOneStep : adjusted;
        return new NextTarget(weight, Reps.of(context.repRange().min()), ProgressionReason.INCREASE);
    }
}
