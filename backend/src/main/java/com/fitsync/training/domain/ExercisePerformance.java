package com.fitsync.training.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * What a client did on one exercise in one completed workout (FR-08): its sets, in the order they were done. When the
 * exercise was done twice in the workout, the sets of both times are together.
 */
public record ExercisePerformance(WorkoutSessionId sessionId, Instant completedAt, List<SetEntry> sets) {

    public ExercisePerformance {
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(completedAt, "completedAt must not be null");
        sets = List.copyOf(sets);
    }

    /** The working sets only: progression and records ignore warm-ups. */
    public List<SetEntry> workingSets() {
        return sets.stream().filter(set -> !set.isWarmup()).toList();
    }

    /** The heaviest weight of a working set; empty when there were only warm-ups. */
    public Optional<Weight> heaviestWorkingWeight() {
        return workingSets().stream().map(SetEntry::weight).max(Weight::compareTo);
    }
}
