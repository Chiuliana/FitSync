package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Result;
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

    /** Reps typed by a client: an error instead of an exception when they are missing or out of range. */
    public static Result<Reps> parse(Integer raw) {
        if (raw == null || raw < 1 || raw > MAX) {
            return Result.failure(TrainingErrors.SET_REPS_INVALID);
        }
        return Result.success(new Reps(raw));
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
