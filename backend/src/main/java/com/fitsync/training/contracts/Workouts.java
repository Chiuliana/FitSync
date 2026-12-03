package com.fitsync.training.contracts;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Training's public view of a client's completed workouts, for the coach's progress view (FR-18). */
public interface Workouts {

    /** The client's workouts completed at or after {@code since}, the most recently completed first. */
    List<WorkoutSummary> completedSince(UUID clientId, Instant since);
}
