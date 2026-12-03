package com.fitsync.training.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * The progression engine (FR-09; specification, section 7): from a client's history on an exercise and the
 * exercise's strategy, the target for the next workout. A domain service in plain Java: no database, no Spring, so
 * every rule and strategy is tested with hand-built histories.
 * <p>
 * It runs the rule chain ({@link ProgressionChain}, Chain of Responsibility), and the increase rule asks the strategy
 * (Strategy) how much to go up.
 */
public final class ProgressionEngine {

    private final ProgressionRule rules;

    public ProgressionEngine(ProgressionRule rules) {
        this.rules = Objects.requireNonNull(rules, "rules must not be null");
    }

    /** The engine with the rules of the specification, in their order. */
    public static ProgressionEngine standard() {
        return new ProgressionEngine(ProgressionChain.standard());
    }

    /**
     * The target for the next workout on {@code exercise}; empty when the history has no working set yet (warm-ups say
     * nothing about progress).
     */
    public Optional<NextTarget> suggest(Exercise exercise, ExerciseHistory history, ProgressionStrategy strategy) {
        if (!history.exerciseId().equals(exercise.id())) {
            throw new IllegalArgumentException("The history of " + history.exerciseId() + " is not about "
                    + exercise.id());
        }
        var useful = history.withWorkingSetsOnly();
        if (useful.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(rules.evaluate(new ProgressionContext(exercise, useful, strategy)));
    }
}
