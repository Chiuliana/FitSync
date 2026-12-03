package com.fitsync.training.domain;

/**
 * The reps a strategy aims for in each top set (FR-09): a set below {@code min} fell short, a set at {@code max} hit
 * the target. For double progression it is a real range (8 to 12); for linear progression both ends are the same.
 */
public record RepRange(int min, int max) {

    public RepRange {
        if (min < 1 || max > Reps.MAX || min > max) {
            throw new IllegalArgumentException("Invalid rep range " + min + "-" + max);
        }
    }

    public static RepRange exactly(int reps) {
        return new RepRange(reps, reps);
    }
}
