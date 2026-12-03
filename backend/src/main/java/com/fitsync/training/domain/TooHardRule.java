package com.fitsync.training.domain;

import java.util.Optional;

/**
 * Rule 2: <b>too hard</b>. If the last workout had a working set at RPE 9.5 or more, or a top set below the bottom of
 * the strategy's range, the weight stays and the target is the bottom of the range (specification, section 7). Going
 * up after a session like that would risk a failed set or an injury.
 */
public final class TooHardRule extends ProgressionRule {

    static final Rpe TOO_HARD_RPE = Rpe.of("9.5");

    @Override
    protected Optional<NextTarget> tryApply(ProgressionContext context) {
        var latest = context.history().latest();
        var range = context.repRange();
        boolean veryHard = latest.hardestRpe().compareTo(TOO_HARD_RPE) >= 0;
        boolean shortOfReps = latest.weakestTopReps() < range.min();
        if (!veryHard && !shortOfReps) {
            return Optional.empty();
        }
        return Optional.of(new NextTarget(context.lastWeight(), Reps.of(range.min()), ProgressionReason.TOO_HARD));
    }
}
