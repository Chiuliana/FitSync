package com.fitsync.training.domain;

import java.util.Objects;

/**
 * Command pattern, a concrete command: a set was removed from one of the session's exercises (FR-07).
 * <p>
 * The command remembers where the set was, so undo puts it back in the same place and the order of the sets (which
 * the progression engine reads) is kept.
 *
 * @param exercise the exercise of the session the set belonged to
 * @param set      the removed set
 * @param position where the set was among the exercise's sets, counted from 0
 */
public record RemoveSetLogCommand(SessionExerciseId exercise, SetEntry set, int position) implements LogCommand {

    public RemoveSetLogCommand {
        Objects.requireNonNull(exercise, "exercise must not be null");
        Objects.requireNonNull(set, "set must not be null");
        if (position < 0) {
            throw new IllegalArgumentException("The position must not be negative");
        }
    }

    @Override
    public void execute(WorkoutSession session) {
        session.exerciseToChange(exercise).removeSet(set.id());
    }

    @Override
    public void undo(WorkoutSession session) {
        session.exerciseToChange(exercise).insertSet(position, set);
    }
}
