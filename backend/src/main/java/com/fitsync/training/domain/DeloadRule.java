package com.fitsync.training.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Rule 1: <b>deload</b>. No progress for 3 sessions in a row means about 10% lighter, to recover and build up again
 * (specification, section 7). The weight is rounded <b>down</b> to the exercise's step, so it is at least 10% lighter
 * and can be loaded. The reps go back to the bottom of the strategy's range.
 * <p>
 * "No progress" is defined by {@link ExerciseHistory#stalledSessions}: the same top weight with no more reps.
 */
public final class DeloadRule extends ProgressionRule {

    static final int STALLED_SESSIONS = 3;
    static final BigDecimal DELOAD_FACTOR = new BigDecimal("0.9");

    @Override
    protected Optional<NextTarget> tryApply(ProgressionContext context) {
        if (context.history().stalledSessions() < STALLED_SESSIONS) {
            return Optional.empty();
        }
        var lighter = context.lastWeight().timesInSteps(DELOAD_FACTOR, context.exercise().weightStep(),
                RoundingMode.DOWN);
        return Optional.of(new NextTarget(lighter, Reps.of(context.repRange().min()), ProgressionReason.DELOAD));
    }
}
