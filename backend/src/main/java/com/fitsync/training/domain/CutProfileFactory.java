package com.fitsync.training.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the training family of a cut (FR-09). In a calorie deficit,
 * recovery changes from day to day, so compound lifts are steered by effort ({@link RpeBasedProgression}): the client
 * keeps their strength without overreaching. Isolation lifts add reps before weight ({@link DoubleProgression}).
 */
public final class CutProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.CUT;
    }

    @Override
    public ProgressionStrategy compoundStrategy() {
        return new RpeBasedProgression();
    }

    @Override
    public ProgressionStrategy isolationStrategy() {
        return new DoubleProgression();
    }
}
