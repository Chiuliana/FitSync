package com.fitsync.training.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;

/**
 * Adds or changes a catalogue exercise (FR-29). Names stay unique, ignoring case; the id of an existing exercise never
 * changes, so workouts, records and plans that use it keep pointing at it.
 */
public final class SaveExerciseHandler implements CommandHandler<SaveExerciseCommand, Result<ExerciseView>> {

    static final BigDecimal MIN_STEP = new BigDecimal("0.25");
    static final BigDecimal MAX_STEP = new BigDecimal("50");

    private final ExerciseRepository exercises;

    public SaveExerciseHandler(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    @Override
    public Class<SaveExerciseCommand> commandType() {
        return SaveExerciseCommand.class;
    }

    @Override
    public Result<ExerciseView> handle(SaveExerciseCommand command) {
        var name = command.name() == null ? "" : command.name().strip();
        var step = command.weightStepKg();
        if (name.isEmpty() || name.length() > Exercise.MAX_NAME_LENGTH
                || !isOneOf(command.muscleGroup(), MuscleGroup.values())
                || !isOneOf(command.equipment(), Equipment.values())
                || !isOneOf(command.type(), ExerciseType.values())
                || step == null || step.compareTo(MIN_STEP) < 0 || step.compareTo(MAX_STEP) > 0 || step.scale() > 2) {
            return Result.failure(TrainingErrors.EXERCISE_INVALID);
        }
        var id = command.id() == null ? new ExerciseId(UUID.randomUUID()) : new ExerciseId(command.id());
        if (command.id() != null && exercises.findById(id).isEmpty()) {
            return Result.failure(TrainingErrors.EXERCISE_NOT_FOUND);
        }
        var taken = exercises.findAll().stream()
                .anyMatch(other -> !other.id().equals(id) && other.name().equalsIgnoreCase(name));
        if (taken) {
            return Result.failure(TrainingErrors.EXERCISE_NAME_TAKEN);
        }
        var exercise = Exercise.of(id, name, MuscleGroup.valueOf(command.muscleGroup()),
                Equipment.valueOf(command.equipment()), ExerciseType.valueOf(command.type()), new Weight(step));
        exercises.save(exercise);
        return Result.success(ExerciseView.of(exercise));
    }

    private static boolean isOneOf(String name, Enum<?>[] values) {
        return name != null && Arrays.stream(values).anyMatch(value -> value.name().equals(name));
    }
}
