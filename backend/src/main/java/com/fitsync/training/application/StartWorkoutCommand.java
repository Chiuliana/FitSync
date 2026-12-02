package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/**
 * Use case FR-05: a client starts a workout. {@code clientId} comes from the access token, never from the request
 * body (NFR-02); {@code notes} is optional.
 */
public record StartWorkoutCommand(UUID clientId, String notes) implements Command<Result<WorkoutView>> {
}
