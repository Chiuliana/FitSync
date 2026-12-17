package com.fitsync.training.domain;

/**
 * <b>Command pattern</b>: one logging action on a workout, written down so it can be undone and redone (FR-07;
 * specification, section 8, pattern 13).
 * <p>
 * <b>The problem.</b> At the gym a client taps fast and makes mistakes: a set logged twice, 100 kg typed instead of
 * 10. FR-07 asks for undo and redo of the latest actions. If the session only kept its current state, the old
 * state would be lost and there would be nothing to go back to.
 * <p>
 * <b>The solution.</b> Each action becomes an object that knows how to do itself ({@link #execute}) and how to do
 * the exact opposite ({@link #undo}). {@link CommandHistory} (the invoker) keeps the actions in order, so undo and
 * redo only take the latest one and call one of these two methods; they never need to know which kind of action it
 * is. A new kind of action is a new class, without changing the history (open/closed principle).
 * <p>
 * Every command carries all the data it needs to reverse itself (for example, the removed set and its position), so
 * it is a plain record of data. That is what lets the history be saved with the session, and, in future work, lets the
 * same objects travel in the offline sync queue.
 * <p>
 * <b>Roles:</b> Command = this interface; ConcreteCommand = {@link AddSetLogCommand}, {@link EditSetLogCommand},
 * {@link RemoveSetLogCommand}; Invoker = {@link CommandHistory}; Receiver = {@link WorkoutSession} (and the
 * {@link SessionExercise} it contains); Client = the {@link WorkoutSession} methods that create the commands.
 * <p>
 * Not to be confused with {@code sharedkernel.Command}, a request message sent through the dispatcher. That one is
 * not undoable; this one is.
 */
public sealed interface LogCommand permits AddSetLogCommand, EditSetLogCommand, RemoveSetLogCommand {

    /**
     * Does the action on the session. Only {@link CommandHistory} can call it, because only this package has an
     * {@link ExercisesToChange}: calling it directly would change the session without writing the action down, so undo
     * would skip it.
     */
    void execute(ExercisesToChange session);

    /** Does the exact opposite of {@link #execute}, leaving the session as it was before; also only for the history. */
    void undo(ExercisesToChange session);
}
