package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import com.fitsync.training.domain.WorkoutSessionRepository;
import java.util.Optional;
import java.util.UUID;

/**
 * Finds a workout only for the client who owns it (NFR-02).
 * <p>
 * Another client's workout gets the same answer as a workout that does not exist, "not found": answering "forbidden"
 * would tell a stranger that the id belongs to somebody's workout.
 */
final class OwnedWorkouts {

    private OwnedWorkouts() {
    }

    static Result<WorkoutSession> toRead(WorkoutSessionRepository sessions, UUID clientId, UUID workoutId) {
        return owned(sessions.findById(new WorkoutSessionId(workoutId)), clientId);
    }

    static Result<WorkoutSession> toChange(WorkoutSessionRepository sessions, UUID clientId, UUID workoutId) {
        return owned(sessions.findForChange(new WorkoutSessionId(workoutId)), clientId);
    }

    private static Result<WorkoutSession> owned(Optional<WorkoutSession> session, UUID clientId) {
        return session.filter(found -> found.isOwnedBy(new ClientId(clientId)))
                .map(Result::success)
                .orElseGet(() -> Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
    }
}
