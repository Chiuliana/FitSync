package com.fitsync.training.domain;

import java.util.Objects;

/**
 * Everything a progression rule may look at (FR-09): the exercise (its weight step and muscle group), the client's
 * history on it (only workouts with working sets, the newest first, never empty) and the exercise's strategy.
 */
public record ProgressionContext(Exercise exercise, ExerciseHistory history, ProgressionStrategy strategy) {

    public ProgressionContext {
        Objects.requireNonNull(exercise, "exercise must not be null");
        Objects.requireNonNull(history, "history must not be null");
        Objects.requireNonNull(strategy, "strategy must not be null");
        if (history.isEmpty()) {
            throw new IllegalArgumentException("The progression engine needs at least one performance");
        }
    }

    /** The reps the strategy aims for, given the history. */
    public RepRange repRange() {
        return strategy.repRange(history);
    }

    /** The top weight of the latest workout: the weight every rule starts from. */
    public Weight lastWeight() {
        return history.latest().topWeight();
    }
}
