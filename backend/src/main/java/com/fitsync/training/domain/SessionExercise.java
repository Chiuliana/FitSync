package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One exercise inside a workout session, with its sets in the order they were done (FR-05).
 * <p>
 * It belongs to the {@link WorkoutSession} aggregate: only the session may change it, so the methods that
 * change it are package-private. Code outside the domain reads it, but changes it only through the session,
 * which checks the session-wide rules first (for example, "a completed session cannot change").
 */
public final class SessionExercise extends Entity<SessionExerciseId> {

    private final ExerciseId exerciseId;
    private final List<SetEntry> sets = new ArrayList<>();

    SessionExercise(SessionExerciseId id, ExerciseId exerciseId) {
        super(id);
        this.exerciseId = Objects.requireNonNull(exerciseId, "exerciseId must not be null");
    }

    void addSet(SetEntry set) {
        Objects.requireNonNull(set, "set must not be null");
        if (sets.contains(set)) {   // entities are equal when their ids are equal
            throw new IllegalArgumentException("The set " + set.id() + " is already in this exercise");
        }
        sets.add(set);
    }

    /** The exercise of the catalogue that was done. */
    public ExerciseId exerciseId() {
        return exerciseId;
    }

    /** The sets in the order they were done; a read-only copy. */
    public List<SetEntry> sets() {
        return List.copyOf(sets);
    }
}
