package com.fitsync.training.domain;

/**
 * Compound exercises move several joints (squat, bench press); isolation exercises move one (biceps curl).
 * The type later chooses the default progression strategy (specification, section 7).
 */
public enum ExerciseType {
    COMPOUND,
    ISOLATION
}
