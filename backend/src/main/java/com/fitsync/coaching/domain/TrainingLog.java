package com.fitsync.coaching.domain;

import java.time.Instant;
import java.util.List;

/** The workouts a client has completed, read from Training (FR-18). */
public interface TrainingLog {

    /** The client's workouts completed at or after {@code since}, the most recently completed first. */
    List<CompletedWorkout> completedSince(ClientId client, Instant since);
}
