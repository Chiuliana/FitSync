package com.fitsync.training.domain;

import java.util.Optional;

/**
 * Rule 4: <b>hold</b>, the last rule, which always applies: keep the weight and aim for one more rep than the weakest
 * top set, within the strategy's range (specification, section 7). For double progression this is how the reps climb
 * from 8 to 12; at the top of the range, the target stays at the top. A strategy that aims for one exact number of reps
 * keeps that number: there the weight carries the progress, not the reps.
 */
public final class HoldRule extends ProgressionRule {

    @Override
    protected Optional<NextTarget> tryApply(ProgressionContext context) {
        return Optional.of(hold(context));
    }

    /** Also the answer of a chain in which no rule applied (see {@link ProgressionRule#evaluate}). */
    static NextTarget hold(ProgressionContext context) {
        var range = context.repRange();
        int oneMore = context.history().latest().weakestTopReps() + 1;
        int target = Math.max(range.min(), Math.min(oneMore, range.max()));
        return new NextTarget(context.lastWeight(), Reps.of(target), ProgressionReason.HOLD);
    }
}
