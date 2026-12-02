package com.fitsync.training.domain;

import java.util.Objects;

/**
 * Command pattern, a concrete command: a set's values were changed (FR-07).
 * <p>
 * A {@link SetEntry} is immutable, so an edit replaces it with a new one that keeps the same id. The command keeps
 * both versions: execute puts {@code after} in place, undo puts {@code before} back.
 *
 * @param exercise the exercise of the session the set belongs to
 * @param before   the set as it was
 * @param after    the set as it is now; same id as {@code before}
 */
public record EditSetLogCommand(SessionExerciseId exercise, SetEntry before, SetEntry after) implements LogCommand {

    public EditSetLogCommand {
        Objects.requireNonNull(exercise, "exercise must not be null");
        Objects.requireNonNull(before, "before must not be null");
        Objects.requireNonNull(after, "after must not be null");
        if (!before.id().equals(after.id())) {
            throw new IllegalArgumentException("An edited set keeps its id");
        }
    }

    @Override
    public void execute(WorkoutSession session) {
        session.exerciseToChange(exercise).replaceSet(after);
    }

    @Override
    public void undo(WorkoutSession session) {
        session.exerciseToChange(exercise).replaceSet(before);
    }
}
