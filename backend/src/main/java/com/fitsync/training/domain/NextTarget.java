package com.fitsync.training.domain;

import java.util.Objects;

/**
 * What the progression engine proposes for the next workout on one exercise: the weight, the reps to aim for in each
 * top set, and why (FR-09). It is a plain value: step 10 keeps it in a {@code ProgressionSuggestion} with the client,
 * the exercise and a status, which the coach approves, edits or blocks (FR-18).
 */
public record NextTarget(Weight weight, Reps reps, ProgressionReason reason) {

    public NextTarget {
        Objects.requireNonNull(weight, "weight must not be null");
        Objects.requireNonNull(reps, "reps must not be null");
        Objects.requireNonNull(reason, "reason must not be null");
    }
}
