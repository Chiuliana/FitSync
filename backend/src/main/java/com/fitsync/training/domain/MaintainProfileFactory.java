package com.fitsync.training.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the training family of keeping the weight (FR-09). Without
 * extra energy, the load cannot go up every session, so every lift earns each increase with reps first
 * ({@link DoubleProgression}): slower, and sustainable. Also the family of a client who has not chosen a goal.
 */
public final class MaintainProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.MAINTAIN;
    }

    @Override
    public ProgressionStrategy compoundStrategy() {
        return new DoubleProgression();
    }

    @Override
    public ProgressionStrategy isolationStrategy() {
        return new DoubleProgression();
    }
}
