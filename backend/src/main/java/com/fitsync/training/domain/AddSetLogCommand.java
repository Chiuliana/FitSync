package com.fitsync.training.domain;

import java.util.Objects;

/**
 * Command pattern, a concrete command: a set was added at the end of one of the session's exercises (FR-05, FR-07).
 * <p>
 * Undo takes the set out again. Redo adds the same set, with the same id, back at the end: the history undoes and
 * redoes strictly in reverse order, so when it redoes, the exercise has exactly the sets it had the first time.
 *
 * @param exercise the exercise of the session the set belongs to
 * @param set      the set that was added
 */
public record AddSetLogCommand(SessionExerciseId exercise, SetEntry set) implements LogCommand {

    public AddSetLogCommand {
        Objects.requireNonNull(exercise, "exercise must not be null");
        Objects.requireNonNull(set, "set must not be null");
    }

    @Override
    public void execute(WorkoutSession session) {
        session.exerciseToChange(exercise).addSet(set);
    }

    @Override
    public void undo(WorkoutSession session) {
        session.exerciseToChange(exercise).removeSet(set.id());
    }
}
