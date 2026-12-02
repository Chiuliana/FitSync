package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.WorkoutSessionRepository;

/**
 * Reads one of the client's workouts (FR-05). A query changes nothing, so it is called directly instead of going
 * through the command dispatcher and its transaction.
 */
public final class GetWorkoutHandler {

    private final WorkoutSessionRepository sessions;

    public GetWorkoutHandler(WorkoutSessionRepository sessions) {
        this.sessions = sessions;
    }

    public Result<WorkoutView> handle(GetWorkoutQuery query) {
        return OwnedWorkouts.toRead(sessions, query.clientId(), query.workoutId()).map(WorkoutView::of);
    }
}
