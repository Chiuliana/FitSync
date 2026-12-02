package com.fitsync.training.domain;

/**
 * Builds the chain of set validation rules in its order (FR-05). This is the only place that knows the order.
 * <p>
 * The order goes from the most basic problem to the most specific, so the client is told the first thing to fix:
 * <ol>
 *   <li>{@link WeightRequiredRule}: is there a weight at all?</li>
 *   <li>{@link WeightStepRule}: can this weight be loaded on this exercise?</li>
 *   <li>{@link WarmupLighterRule}: does the set fit with the sets already logged?</li>
 * </ol>
 */
public final class SetValidationChain {

    private SetValidationChain() {
    }

    /** A new chain each time: handlers hold a link to the next one, so a chain is not shared by accident. */
    public static SetValidationHandler standard() {
        SetValidationHandler first = new WeightRequiredRule();
        first.setNext(new WeightStepRule())
                .setNext(new WarmupLighterRule());
        return first;
    }
}
