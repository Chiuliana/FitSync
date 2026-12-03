package com.fitsync.training.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * <b>Chain of Responsibility pattern</b>: one rule of the progression engine (FR-09; specification, section 7 and
 * section 8, pattern 14). The same shape as {@link SetValidationHandler}, used here for a different problem.
 * <p>
 * <b>The problem.</b> The engine must decide between deload, too hard, increase and hold, <i>in this order</i>: the
 * first rule that matches wins (a client stuck for three sessions needs a deload, even if the last session also felt
 * easy). As one method, that is a long {@code if}/{@code else if} block where the order is buried in the code, a rule
 * cannot be tested alone, and adding a rule means editing the block.
 * <p>
 * <b>The solution.</b> Each rule is a small handler. If it applies, it answers and the chain stops; otherwise it
 * passes the question to the next rule. The order is written in one place, {@link ProgressionChain}.
 * <p>
 * <b>Roles:</b> Handler = this class; ConcreteHandler = {@link DeloadRule}, {@link TooHardRule}, {@link IncreaseRule},
 * {@link HoldRule}; Client = {@link ProgressionEngine}.
 */
public abstract class ProgressionRule {

    private ProgressionRule next;

    /** Links the rule that runs after this one, and returns it: {@code first.setNext(second).setNext(third)}. */
    public ProgressionRule setNext(ProgressionRule next) {
        this.next = Objects.requireNonNull(next, "next must not be null");
        return next;
    }

    /**
     * This rule's answer if it applies, otherwise the rest of the chain's. If no rule of the chain applies, the answer
     * is a hold, so the engine always suggests something.
     */
    public final NextTarget evaluate(ProgressionContext context) {
        return tryApply(context)
                .or(() -> Optional.ofNullable(next).map(rule -> rule.evaluate(context)))
                .orElseGet(() -> HoldRule.hold(context));
    }

    /** The answer when this rule applies, empty when it does not. */
    protected abstract Optional<NextTarget> tryApply(ProgressionContext context);
}
