package com.fitsync.training.application;

import com.fitsync.training.domain.Exercise;
import java.math.BigDecimal;
import java.util.UUID;

/** An exercise of the catalogue in plain types for the web layer. */
public record ExerciseView(UUID id, String name, String muscleGroup, String equipment, String type,
                           BigDecimal weightStepKg) {

    static ExerciseView of(Exercise exercise) {
        return new ExerciseView(
                exercise.id().value(),
                exercise.name(),
                exercise.muscleGroup().name(),
                exercise.equipment().name(),
                exercise.type().name(),
                exercise.weightStep().kg());
    }
}
