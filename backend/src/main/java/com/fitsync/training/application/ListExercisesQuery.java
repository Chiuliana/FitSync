package com.fitsync.training.application;

/** Read the exercise catalogue (FR-04), optionally only one muscle group; {@code null} means all of them. */
public record ListExercisesQuery(String muscleGroup) {
}
