package com.fitsync.training.domain;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Command pattern, the invoker: the order of a session's logging actions, for undo and redo (FR-07).
 * <p>
 * It keeps two stacks, like two piles of cards:
 * <ul>
 *   <li><b>done</b>: the actions that are in effect, the latest on top. Undo takes the top one, reverses it and
 *       moves it to the other pile.</li>
 *   <li><b>undone</b>: the actions that were undone, the latest undone on top. Redo takes the top one, does it
 *       again and moves it back.</li>
 * </ul>
 * A new action empties the undone pile: those actions were based on a state that no longer exists, so redoing them
 * could change the wrong set.
 * <p>
 * The history does not know what any action does; it only calls {@link LogCommand#execute} and
 * {@link LogCommand#undo}. It does not check the session's rules either: {@link WorkoutSession} checks them before
 * it creates a command or asks for an undo.
 */
public final class CommandHistory {

    private final Deque<LogCommand> done = new ArrayDeque<>();
    private final Deque<LogCommand> undone = new ArrayDeque<>();

    /** Does a new action on the session and writes it down. */
    void perform(LogCommand command, WorkoutSession session) {
        Objects.requireNonNull(command, "command must not be null");
        command.execute(session::exerciseToChange);
        done.push(command);
        undone.clear();
    }

    /** Reverses the latest action that is in effect and returns it. */
    LogCommand undo(WorkoutSession session) {
        if (done.isEmpty()) {
            throw new IllegalStateException("There is nothing to undo");
        }
        var command = done.pop();
        command.undo(session::exerciseToChange);
        undone.push(command);
        return command;
    }

    /** Does again the latest undone action and returns it. */
    LogCommand redo(WorkoutSession session) {
        if (undone.isEmpty()) {
            throw new IllegalStateException("There is nothing to redo");
        }
        var command = undone.pop();
        command.execute(session::exerciseToChange);
        done.push(command);
        return command;
    }

    /**
     * Puts back a history that was saved with the session, without executing anything: the session's sets already
     * show the effect of the done actions. Used only by {@link WorkoutSessionBuilder} when a session is loaded.
     *
     * @param doneLatestFirst   the actions in effect, the latest first (as {@link #done()} gives them)
     * @param undoneLatestFirst the undone actions, the latest undone first (as {@link #undone()} gives them)
     */
    void restore(List<LogCommand> doneLatestFirst, List<LogCommand> undoneLatestFirst) {
        done.clear();
        undone.clear();
        done.addAll(doneLatestFirst);       // addAll appends, so the first element stays on top
        undone.addAll(undoneLatestFirst);
    }

    /** Forgets every action; used when the session is completed and can no longer undo. */
    void clear() {
        done.clear();
        undone.clear();
    }

    public boolean canUndo() {
        return !done.isEmpty();
    }

    public boolean canRedo() {
        return !undone.isEmpty();
    }

    /** The actions in effect, the latest first; a read-only copy. */
    public List<LogCommand> done() {
        return List.copyOf(done);
    }

    /** The undone actions, the latest undone first; a read-only copy. */
    public List<LogCommand> undone() {
        return List.copyOf(undone);
    }
}
