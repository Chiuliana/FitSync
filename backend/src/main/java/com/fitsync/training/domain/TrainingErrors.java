package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;

/** The business errors of the Training module, each with a stable code that the frontend can rely on. */
public final class TrainingErrors {

    public static final DomainError MUSCLE_GROUP_UNKNOWN =
            new DomainError("training.muscle-group.unknown",
                    "The muscle group must be one of CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, QUADRICEPS, "
                            + "HAMSTRINGS, GLUTES, CALVES or CORE");

    public static final DomainError WORKOUT_COMPLETED =
            new DomainError("training.workout.completed", "A completed workout can no longer be changed");

    public static final DomainError SESSION_EXERCISE_NOT_FOUND =
            new DomainError("training.workout.exercise-not-found", "This exercise is not part of the workout");

    public static final DomainError SET_WEIGHT_REQUIRED =
            new DomainError("training.set.weight-required",
                    "This exercise is done with external weight, so the weight must be greater than zero");

    public static final DomainError SET_WARMUP_TOO_HEAVY =
            new DomainError("training.set.warmup-too-heavy",
                    "A warm-up set must be lighter than the heaviest working set of the exercise");

    /** The message names the step, so the client sees which weights are possible. */
    public static DomainError setWeightNotOnStep(Weight step) {
        return new DomainError("training.set.weight-step",
                "The weight must be a multiple of this exercise's step (" + step + ")");
    }

    private TrainingErrors() {
    }
}
