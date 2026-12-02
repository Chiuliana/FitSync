package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-07: remove a set from the client's workout; it can be undone. */
public record RemoveSetCommand(UUID clientId, UUID workoutId, UUID setId) implements Command<Result<WorkoutView>> {
}
