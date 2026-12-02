package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainError;

/** The business errors of the Training module, each with a stable code that the frontend can rely on. */
public final class TrainingErrors {

    public static final DomainError MUSCLE_GROUP_UNKNOWN =
            new DomainError("training.muscle-group.unknown",
                    "The muscle group must be one of CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, QUADRICEPS, "
                            + "HAMSTRINGS, GLUTES, CALVES or CORE");

    private TrainingErrors() {
    }
}
