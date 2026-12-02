package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case FR-05: log a set of one exercise of the client's workout.
 *
 * @param sessionExerciseId the exercise inside the workout (from {@code WorkoutView.SessionExerciseView.id})
 * @param rpe               required for a working set, absent for a warm-up set
 */
public record AddSetCommand(UUID clientId, UUID workoutId, UUID sessionExerciseId, Integer reps, BigDecimal weightKg,
                            BigDecimal rpe, boolean warmup) implements Command<Result<WorkoutView>> {
}
