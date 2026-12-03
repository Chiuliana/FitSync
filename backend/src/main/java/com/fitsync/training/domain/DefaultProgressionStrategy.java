package com.fitsync.training.domain;

/**
 * Which progression strategy an exercise uses when nothing else decides (FR-09; specification, section 7, the table of
 * strategies): linear progression for compound exercises, double progression for isolation exercises.
 * <p>
 * Week 4 replaces this choice with an <b>Abstract Factory</b> chosen by the client's goal (specification, section 8,
 * pattern 4); until then, this is the rule the specification gives per exercise type. The strategies hold no state,
 * so the same objects are shared.
 */
public final class DefaultProgressionStrategy {

    private static final ProgressionStrategy LINEAR = new LinearProgression();
    private static final ProgressionStrategy DOUBLE = new DoubleProgression();

    public static ProgressionStrategy forExercise(Exercise exercise) {
        return switch (exercise.type()) {
            case COMPOUND -> LINEAR;
            case ISOLATION -> DOUBLE;
        };
    }

    private DefaultProgressionStrategy() {
    }
}
