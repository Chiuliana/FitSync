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

    /** Puts a set back at a given position (undoing a removal, FR-07); the sets after it move one place down. */
    void insertSet(int position, SetEntry set) {
        Objects.requireNonNull(set, "set must not be null");
        if (sets.contains(set)) {
            throw new IllegalArgumentException("The set " + set.id() + " is already in this exercise");
        }
        if (position < 0 || position > sets.size()) {
            throw new IllegalArgumentException("There is no position " + position + " among " + sets.size() + " sets");
        }
        sets.add(position, set);
    }

    /** Takes a set out and returns the position it had (FR-07). */
    int removeSet(SetEntryId id) {
        int position = positionOf(id);
        sets.remove(position);
        return position;
    }

    /** Puts a new version of a set in the place of the set with the same id (FR-07). */
    void replaceSet(SetEntry newVersion) {
        Objects.requireNonNull(newVersion, "newVersion must not be null");
        sets.set(positionOf(newVersion.id()), newVersion);
    }

    /** Where the set is among this exercise's sets, counted from 0. */
    int positionOf(SetEntryId id) {
        for (int position = 0; position < sets.size(); position++) {
            if (sets.get(position).id().equals(id)) {
                return position;
            }
        }
        throw new IllegalArgumentException("The set " + id + " is not in this exercise");
    }

    /** Whether one of this exercise's sets has this id. */
    boolean containsSet(SetEntryId id) {
        return sets.stream().anyMatch(set -> set.id().equals(id));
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
