package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.Result;

/** The main muscle group an exercise trains (FR-04). */
public enum MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    BICEPS,
    TRICEPS,
    QUADRICEPS,
    HAMSTRINGS,
    GLUTES,
    CALVES,
    CORE;

    public static Result<MuscleGroup> parse(String raw) {
        return Choices.parse(MuscleGroup.class, raw, TrainingErrors.MUSCLE_GROUP_UNKNOWN);
    }
}
