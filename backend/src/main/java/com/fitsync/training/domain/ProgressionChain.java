package com.fitsync.training.domain;

/**
 * Builds the chain of progression rules in the order of the specification, section 7. This is the only place that
 * knows the order:
 * <ol>
 *   <li>{@link DeloadRule}: stuck for 3 sessions? Go lighter, whatever else is true.</li>
 *   <li>{@link TooHardRule}: was the last session too hard? Keep the weight.</li>
 *   <li>{@link IncreaseRule}: two good sessions in a row? Go up, as the strategy says.</li>
 *   <li>{@link HoldRule}: otherwise, one more rep.</li>
 * </ol>
 */
public final class ProgressionChain {

    private ProgressionChain() {
    }

    /** A new chain each time: rules hold a link to the next one, so a chain is not shared by accident. */
    public static ProgressionRule standard() {
        ProgressionRule first = new DeloadRule();
        first.setNext(new TooHardRule())
                .setNext(new IncreaseRule())
                .setNext(new HoldRule());
        return first;
    }
}
