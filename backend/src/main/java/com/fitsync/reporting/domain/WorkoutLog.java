package com.fitsync.reporting.domain;

import java.util.List;

/** Port: a client's completed workouts (Training). */
public interface WorkoutLog {

    /** The workouts completed on the days of {@code period}, the oldest first. */
    List<WorkoutDone> completedIn(UserId client, Period period);
}
