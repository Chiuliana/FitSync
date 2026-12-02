package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-07: redo the latest undone set change of the client's workout. */
public record RedoCommand(UUID clientId, UUID workoutId) implements Command<Result<WorkoutView>> {
}
