package com.fitsync.training.domain;

/**
 * <b>Strategy pattern</b>: one way of progressing on an exercise (FR-09; specification, section 7 and section 8,
 * pattern 10).
 * <p>
 * <b>The problem.</b> "Go heavier" does not mean the same thing for every exercise: a squat adds weight every time,
 * a cable fly first climbs from 8 to 12 reps, an advanced lifter adjusts the weight by how hard the sets felt. Written
 * inside the rules, each rule would need a {@code switch} over the method, repeated wherever the method matters, and a
 * new method would mean changing every rule.
 * <p>
 * <b>The solution.</b> Each method is a class behind this interface, and the rules only call it. The
 * {@link IncreaseRule} decides <i>whether</i> to go up; the strategy decides <i>how much</i>. A strategy is chosen per
 * exercise and can be swapped without touching a rule; a new method is a new class.
 * <p>
 * <b>Roles:</b> Strategy = this interface; ConcreteStrategy = {@link LinearProgression}, {@link DoubleProgression},
 * {@link RpeBasedProgression}; Context = the progression rules, through {@link ProgressionContext}.
 */
public interface ProgressionStrategy {

    /** The reps this method aims for in each top set, given the client's history (never empty). */
    RepRange repRange(ExerciseHistory history);

    /**
     * The next target after a success, when {@link IncreaseRule} has decided that the client is ready to go up. Every
     * weight returned is a whole number of the exercise's steps, so it can be loaded.
     */
    NextTarget increase(ProgressionContext context);
}
