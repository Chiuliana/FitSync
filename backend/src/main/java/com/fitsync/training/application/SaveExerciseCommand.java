package com.fitsync.training.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case FR-29: the administrator adds an exercise to the catalogue ({@code id == null}) or changes one.
 * Photos of the exercise are Media, future work.
 */
public record SaveExerciseCommand(UUID id, String name, String muscleGroup, String equipment, String type,
                                  BigDecimal weightStepKg) implements Command<Result<ExerciseView>> {
}
