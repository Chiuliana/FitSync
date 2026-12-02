package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;

/**
 * The number of repetitions done in one set: from 1 to {@value #MAX}.
 * <p>
 * Zero is refused on purpose: a set with no repetition was not done, so it is not logged.
 */
public record Reps(int value) implements ValueObject, Comparable<Reps> {

    public static final int MAX = 100;

    public Reps {
        if (value < 1 || value > MAX) {
            throw new IllegalArgumentException("Reps must be between 1 and " + MAX + ": " + value);
        }
    }

    public static Reps of(int value) {
        return new Reps(value);
    }

    @Override
    public int compareTo(Reps other) {
        return Integer.compare(value, other.value);
    }

    @Override
    public String toString() {
        return value + " reps";
    }
}
