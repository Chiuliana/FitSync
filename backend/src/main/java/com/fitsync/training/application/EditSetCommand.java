package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case FR-07: change the values of a set already logged in the client's workout; it can be undone.
 *
 * @param rpe required for a working set, absent for a warm-up set
 */
public record EditSetCommand(UUID clientId, UUID workoutId, UUID setId, Integer reps, BigDecimal weightKg,
                             BigDecimal rpe, boolean warmup) implements Command<Result<WorkoutView>> {
}
