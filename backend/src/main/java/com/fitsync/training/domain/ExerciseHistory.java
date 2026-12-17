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

    // --- what the progression engine reads (FR-09)

    /** The same history without the workouts where the exercise had only warm-ups: they say nothing about progress. */
    public ExerciseHistory withWorkingSetsOnly() {
        return new ExerciseHistory(exerciseId, performances.stream().filter(ExercisePerformance::hasWorkingSets).toList());
    }

    /** The most recent performance. */
    public ExercisePerformance latest() {
        if (performances.isEmpty()) {
            throw new IllegalStateException("The history of " + exerciseId + " is empty");
        }
        return performances.getFirst();
    }

    /** The {@code count} most recent performances, the newest first; fewer if the history is shorter. */
    public List<ExercisePerformance> latest(int count) {
        return performances.subList(0, Math.min(count, performances.size()));
    }

    /**
     * The most reps of a top set since the client came to their current top weight: the latest workout and those
     * just before it with the same top weight. It is what the client has shown they can do with that weight, so one
     * worse workout does not lower it; a workout with another weight in between starts it again.
     */
    public int bestRepsAtCurrentWeight() {
        var current = latest().topWeight();
        return performances.stream()
                .takeWhile(performance -> performance.topWeight().equals(current))
                .mapToInt(ExercisePerformance::bestTopReps)
                .max().orElseThrow();
    }

    /**
     * How many sessions in a row, counting back from the latest, went no better than the one before them (see
     * {@link ExercisePerformance#stalledComparedTo}). Three stalled sessions need four performances.
     */
    public int stalledSessions() {
        int stalled = 0;
        for (int i = 0; i + 1 < performances.size(); i++) {
            if (!performances.get(i).stalledComparedTo(performances.get(i + 1))) {
                break;
            }
            stalled++;
        }
        return stalled;
    }
}
