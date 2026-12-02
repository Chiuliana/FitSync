package com.fitsync.training.domain;

import java.util.List;
import java.util.Objects;

/**
 * A client's history on one exercise (FR-08): their performances in completed workouts, the newest first. The history
 * screen shows it, and the progression engine (FR-09) decides from it.
 * <p>
 * Workouts in progress are never part of it: a half-done workout would make the progression engine decide from
 * unfinished data.
 */
public record ExerciseHistory(ExerciseId exerciseId, List<ExercisePerformance> performances) {

    public ExerciseHistory {
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        performances = List.copyOf(performances);
    }

    /**
     * Builds the history from completed sessions given newest first; only the exercise's sets are kept.
     *
     * @throws IllegalArgumentException when a session is in progress or does not contain the exercise
     */
    public static ExerciseHistory of(ExerciseId exerciseId, List<WorkoutSession> completedNewestFirst) {
        return new ExerciseHistory(exerciseId, completedNewestFirst.stream()
                .map(session -> performanceIn(session, exerciseId))
                .toList());
    }

    private static ExercisePerformance performanceIn(WorkoutSession session, ExerciseId exerciseId) {
        var completedAt = session.completedAt().orElseThrow(
                () -> new IllegalArgumentException("The session " + session.id() + " is still in progress"));
        var occurrences = session.exercises().stream()
                .filter(exercise -> exercise.exerciseId().equals(exerciseId))
                .toList();
        if (occurrences.isEmpty()) {
            throw new IllegalArgumentException("The session " + session.id() + " has no " + exerciseId);
        }
        var sets = occurrences.stream().flatMap(exercise -> exercise.sets().stream()).toList();
        return new ExercisePerformance(session.id(), completedAt, sets);
    }

    public boolean isEmpty() {
        return performances.isEmpty();
    }
}
