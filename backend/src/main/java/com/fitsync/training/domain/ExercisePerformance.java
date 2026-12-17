package com.fitsync.training.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

    public boolean hasWorkingSets() {
        return !workingSets().isEmpty();
    }

    // --- what the progression engine reads (FR-09); call these only when there is a working set

    /** The heaviest working weight: the weight the progression is about ("top sets"). */
    public Weight topWeight() {
        return heaviestWorkingWeight().orElseThrow(
                () -> new IllegalStateException("The performance in " + sessionId + " has no working set"));
    }

    /** The working sets done with the top weight; lighter back-off sets do not decide the progression. */
    public List<SetEntry> topSets() {
        var top = topWeight();
        return workingSets().stream().filter(set -> set.weight().equals(top)).toList();
    }

    /** The fewest reps of a top set: the set that shows how close the client is to the target. */
    public int weakestTopReps() {
        return topSets().stream().mapToInt(set -> set.reps().value()).min().orElseThrow();
    }

    /** The most reps of a top set. */
    public int bestTopReps() {
        return topSets().stream().mapToInt(set -> set.reps().value()).max().orElseThrow();
    }

    /** All reps done with the top weight, to tell whether a session went better than the one before. */
    public int totalTopReps() {
        return topSets().stream().mapToInt(set -> set.reps().value()).sum();
    }

    /** The highest RPE of a working set: how hard the hardest set felt. */
    public Rpe hardestRpe() {
        return workingSets().stream().map(set -> set.rpe().orElseThrow()).max(Rpe::compareTo).orElseThrow();
    }

    /** The average RPE of the top sets, used by the RPE-based strategy. */
    public BigDecimal averageTopRpe() {
        var sum = topSets().stream().map(set -> set.rpe().orElseThrow().value())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(topSets().size()), 2, RoundingMode.HALF_UP);
    }

    /** Whether every top set reached {@code targetReps} and every working set felt at most {@code maxRpe}. */
    public boolean hitTarget(int targetReps, Rpe maxRpe) {
        return weakestTopReps() >= targetReps && hardestRpe().compareTo(maxRpe) <= 0;
    }

    /**
     * Whether this session went no better than {@code previous}: the same top weight and no more reps with it. A
     * heavier or a lighter top weight is not a stall (a lighter one is a fresh start, e.g. right after a deload).
     */
    public boolean stalledComparedTo(ExercisePerformance previous) {
        return topWeight().equals(previous.topWeight()) && totalTopReps() <= previous.totalTopReps();
    }
}
