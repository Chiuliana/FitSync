package com.fitsync.training.domain;

import java.util.List;
import java.util.Objects;

/**
 * What the set validation rules need to know besides the set itself (FR-05).
 *
 * @param exercise  the catalogue exercise the set is done on (its equipment and weight step)
 * @param otherSets the sets already logged for this exercise in the session, without the set being validated;
 *                  when a set is edited (FR-07), its old version is left out, so it is not compared with itself
 */
public record SetValidationContext(Exercise exercise, List<SetEntry> otherSets) {

    public SetValidationContext {
        Objects.requireNonNull(exercise, "exercise must not be null");
        otherSets = List.copyOf(otherSets);
    }

    /** The context for a new set of a session exercise; the catalogue exercise must be the one it refers to. */
    public static SetValidationContext forNewSet(Exercise exercise, SessionExercise sessionExercise) {
        if (!exercise.id().equals(sessionExercise.exerciseId())) {
            throw new IllegalArgumentException("The session exercise " + sessionExercise.id()
                    + " is not done on the exercise " + exercise.id());
        }
        return new SetValidationContext(exercise, sessionExercise.sets());
    }

    /**
     * The context for the new values of an existing set (FR-07): the other sets of its exercise, without its old
     * version, so the set is not compared with itself.
     */
    public static SetValidationContext forEditedSet(Exercise exercise, SessionExercise sessionExercise,
                                                    SetEntryId editedSet) {
        var context = forNewSet(exercise, sessionExercise);
        return new SetValidationContext(exercise,
                context.otherSets().stream().filter(set -> !set.id().equals(editedSet)).toList());
    }
}
