package com.fitsync.training.domain;

/**
 * Strategy: <b>double progression</b>, for isolation exercises and machines (specification, section 7). Within the
 * 8–12 range the reps go up first (that is the {@link HoldRule}: one more rep each time); when every top set reaches
 * 12, the weight goes up by the exercise's smallest step and the reps go back to 8.
 * <p>
 * Small muscles cannot take +2.5 kg every week, so the reps carry the progress until the next step is earned.
 */
public final class DoubleProgression implements ProgressionStrategy {

    static final RepRange RANGE = new RepRange(8, 12);

    @Override
    public RepRange repRange(ExerciseHistory history) {
        return RANGE;
    }

    @Override
    public NextTarget increase(ProgressionContext context) {
        return new NextTarget(context.lastWeight().plus(context.exercise().weightStep()), Reps.of(RANGE.min()),
                ProgressionReason.INCREASE);
    }
}
