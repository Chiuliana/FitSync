package com.fitsync.training.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.util.Objects;

/**
 * An exercise of the catalogue (FR-04). In Phase 1 the catalogue is read-only: it comes from a Flyway seed
 * and is administered only in Phase 2 (FR-29).
 * <p>
 * The {@code weightStep} is the smallest possible increase on this exercise (two 1.25 kg plates on a barbell,
 * one plate of the machine's stack); the progression engine never suggests a smaller jump.
 */
public final class Exercise extends AggregateRoot<ExerciseId> {

    public static final int MAX_NAME_LENGTH = 100;

    private final String name;
    private final MuscleGroup muscleGroup;
    private final Equipment equipment;
    private final ExerciseType type;
    private final Weight weightStep;

    private Exercise(ExerciseId id, String name, MuscleGroup muscleGroup, Equipment equipment, ExerciseType type,
                     Weight weightStep) {
        super(id);
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Exercise name must have 1 to " + MAX_NAME_LENGTH + " characters");
        }
        Objects.requireNonNull(weightStep, "weightStep must not be null");
        if (!weightStep.isPositive()) {
            throw new IllegalArgumentException("The weight step must be greater than zero");
        }
        this.name = name;
        this.muscleGroup = Objects.requireNonNull(muscleGroup, "muscleGroup must not be null");
        this.equipment = Objects.requireNonNull(equipment, "equipment must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.weightStep = weightStep;
    }

    public static Exercise of(ExerciseId id, String name, MuscleGroup muscleGroup, Equipment equipment,
                              ExerciseType type, Weight weightStep) {
        return new Exercise(id, name, muscleGroup, equipment, type, weightStep);
    }

    public String name() {
        return name;
    }

    public MuscleGroup muscleGroup() {
        return muscleGroup;
    }

    public Equipment equipment() {
        return equipment;
    }

    public ExerciseType type() {
        return type;
    }

    public Weight weightStep() {
        return weightStep;
    }
}
