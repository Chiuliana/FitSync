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

    private TrainingErrors() {
    }
}
