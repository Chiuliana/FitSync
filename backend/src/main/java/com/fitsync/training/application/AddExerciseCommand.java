package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-05: add an exercise of the catalogue at the end of one of the client's workouts. */
public record AddExerciseCommand(UUID clientId, UUID workoutId, UUID exerciseId)
        implements Command<Result<WorkoutView>> {
}
