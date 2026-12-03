package com.fitsync.training.domain;

import java.util.Optional;

/**
 * Rule 3: <b>increase</b>. If every top set reached the target reps (the top of the strategy's range) at RPE 8 or less,
 * in the last 2 workouts and with the same weight, the client is ready to go up (specification, section 7).
 * <p>
 * This rule decides only <i>whether</i>; <i>how much</i> is the strategy's job ({@link ProgressionStrategy#increase}).
 * That is where the two patterns meet: Chain of Responsibility picks the rule, Strategy shapes its answer.
 */
public final class IncreaseRule extends ProgressionRule {

    static final int SUCCESSFUL_SESSIONS = 2;
    static final Rpe MAX_RPE = Rpe.of("8");

    @Override
    protected Optional<NextTarget> tryApply(ProgressionContext context) {
        var recent = context.history().latest(SUCCESSFUL_SESSIONS);
        int target = context.repRange().max();
        boolean ready = recent.size() == SUCCESSFUL_SESSIONS
                && recent.stream().allMatch(performance -> performance.topWeight().equals(context.lastWeight())
                        && performance.hitTarget(target, MAX_RPE));
        return ready ? Optional.of(context.strategy().increase(context)) : Optional.empty();
    }
}
