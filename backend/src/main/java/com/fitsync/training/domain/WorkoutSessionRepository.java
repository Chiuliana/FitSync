package com.fitsync.training.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Port: where workout sessions are kept (FR-05). Each call loads or saves a whole session with its exercises and sets. */
public interface WorkoutSessionRepository {

    /** Loads a session to read it. */
    Optional<WorkoutSession> findById(WorkoutSessionId id);

    /**
     * Loads a session to change it, and keeps other changes to the same session waiting until this one is saved.
     * <p>
     * Without the wait, two quick taps on "add set" could both load the session with N sets, each add one, and the
     * second save would write back its N + 1 sets over the first one's: a set would be lost. Must be called inside
     * the transaction that will save the session.
     */
    Optional<WorkoutSession> findForChange(WorkoutSessionId id);

    /**
     * The client's completed sessions that contain the exercise, the most recently completed first, at most
     * {@code limit} of them (FR-08). Sessions in progress are left out.
     */
    List<WorkoutSession> findCompletedWithExercise(ClientId client, ExerciseId exercise, int limit);

    /** The client's sessions completed at or after {@code since}, the most recently completed first (FR-18). */
    List<WorkoutSession> findCompletedSince(ClientId client, Instant since);

    /** Inserts a new session or replaces a stored one, including its exercises and sets. */
    void save(WorkoutSession session);
}
