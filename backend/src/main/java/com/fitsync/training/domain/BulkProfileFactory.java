package com.fitsync.training.domain;

/**
 * <b>Abstract Factory pattern, a ConcreteFactory</b>: the training family of a bulk (FR-09). A calorie surplus fuels
 * adding load after every success: compound lifts progress linearly ({@link LinearProgression}), isolation lifts by
 * double progression ({@link DoubleProgression}), the specification's table of strategies (section 7).
 */
public final class BulkProfileFactory implements GoalProfileFactory {

    @Override
    public Goal goal() {
        return Goal.BULK;
    }

    @Override
    public ProgressionStrategy compoundStrategy() {
        return new LinearProgression();
    }

    @Override
    public ProgressionStrategy isolationStrategy() {
        return new DoubleProgression();
    }
}
