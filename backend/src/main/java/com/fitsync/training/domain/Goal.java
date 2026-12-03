package com.fitsync.training.domain;

import java.util.function.Supplier;

/**
 * The client's goal, as Training uses it (FR-03, FR-09): it chooses the {@link GoalProfileFactory} that creates the
 * client's progression strategies. Training's own copy of the profile's value: modules share only their
 * {@code contracts}, so the goal reaches Training as text and is translated at the border.
 */
public enum Goal {
    CUT(CutProfileFactory::new),
    BULK(BulkProfileFactory::new),
    MAINTAIN(MaintainProfileFactory::new);

    /** A client who has not chosen a goal is not cutting or bulking. */
    public static final Goal DEFAULT = MAINTAIN;

    private final Supplier<GoalProfileFactory> factory;

    Goal(Supplier<GoalProfileFactory> factory) {
        this.factory = factory;
    }

    /** The concrete factory for this goal; the only place a goal turns into a factory. */
    public GoalProfileFactory factory() {
        return factory.get();
    }
}
