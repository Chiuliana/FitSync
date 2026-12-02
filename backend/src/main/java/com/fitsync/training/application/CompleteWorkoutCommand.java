package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-05: complete the client's workout; it triggers the progression flow (FR-09). */
public record CompleteWorkoutCommand(UUID clientId, UUID workoutId) implements Command<Result<WorkoutView>> {
}
