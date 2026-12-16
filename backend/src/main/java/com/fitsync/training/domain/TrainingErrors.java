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

    public static final DomainError WORKOUT_HAS_NO_WORKING_SET =
            new DomainError("training.workout.no-working-set",
                    "A workout needs at least one working set before it can be completed");

    public static final DomainError SET_NOT_FOUND =
            new DomainError("training.workout.set-not-found", "This set is not part of the workout");

    public static final DomainError NOTHING_TO_UNDO =
            new DomainError("training.workout.nothing-to-undo", "There is no change to undo");

    public static final DomainError NOTHING_TO_REDO =
            new DomainError("training.workout.nothing-to-redo", "There is no undone change to redo");

    public static final DomainError SET_WEIGHT_REQUIRED =
            new DomainError("training.set.weight-required",
                    "This exercise is done with external weight, so the weight must be greater than zero");

    public static final DomainError SET_WARMUP_TOO_HEAVY =
            new DomainError("training.set.warmup-too-heavy",
                    "A warm-up set must be lighter than the heaviest working set of the exercise");

    public static final DomainError SET_LIGHTER_THAN_WARMUP =
            new DomainError("training.set.lighter-than-warmup",
                    "A warm-up set of this exercise is as heavy as this working set or heavier; correct the warm-up first");

    public static final DomainError SET_REPS_INVALID =
            new DomainError("training.set.reps.invalid", "Reps must be a whole number from 1 to " + Reps.MAX);

    public static final DomainError SET_WEIGHT_INVALID =
            new DomainError("training.set.weight.invalid",
                    "The weight must be from 0 to " + Weight.MAX_KG + " kg, with at most two decimals");

    public static final DomainError SET_RPE_INVALID =
            new DomainError("training.set.rpe.invalid", "The RPE must be from 1 to 10, in steps of 0.5");

    public static final DomainError SET_RPE_REQUIRED =
            new DomainError("training.set.rpe.required", "A working set needs an RPE");

    public static final DomainError SET_WARMUP_HAS_RPE =
            new DomainError("training.set.warmup-has-rpe", "A warm-up set has no RPE");

    public static final DomainError WORKOUT_NOT_FOUND =
            new DomainError("training.workout.not-found", "There is no such workout");

    public static final DomainError WORKOUT_NOTES_TOO_LONG =
            new DomainError("training.workout.notes.too-long",
                    "Notes must have at most " + WorkoutSession.MAX_NOTES_LENGTH + " characters");

    public static final DomainError EXERCISE_NOT_FOUND =
            new DomainError("training.exercise.not-found", "There is no such exercise in the catalogue");

    public static final DomainError SUGGESTION_NOT_FOUND =
            new DomainError("training.suggestion.not-found",
                    "There is no suggestion for this exercise yet: complete a workout with it first");

    public static final DomainError SUGGESTION_UNKNOWN =
            new DomainError("training.suggestion.unknown", "There is no such suggestion for this client");

    public static final DomainError SUGGESTION_ALREADY_REVIEWED =
            new DomainError("training.suggestion.already-reviewed",
                    "Only a proposed suggestion can be reviewed: this one was already reviewed or replaced by a "
                            + "newer workout");

    public static final DomainError REVIEW_DECISION_UNKNOWN =
            new DomainError("training.suggestion.decision-unknown",
                    "The decision must be APPROVE, MODIFY or BLOCK");

    /** The message names the step, so the client sees which weights are possible. */
    public static DomainError setWeightNotOnStep(Weight step) {
        return new DomainError("training.set.weight-step",
                "The weight must be a multiple of this exercise's step (" + step + ")");
    }

    public static final DomainError EXERCISE_INVALID =
            new DomainError("training.exercise.invalid",
                    "An exercise needs a name of 1 to " + Exercise.MAX_NAME_LENGTH + " characters, a known muscle group, "
                            + "equipment (BARBELL, DUMBBELL, MACHINE, CABLE, BODYWEIGHT), a type (COMPOUND, ISOLATION) "
                            + "and a weight step of 0.25 to 50 kg");

    public static final DomainError EXERCISE_NAME_TAKEN =
            new DomainError("training.exercise.name-taken", "The catalogue already has an exercise with this name");

    private TrainingErrors() {
    }
}
