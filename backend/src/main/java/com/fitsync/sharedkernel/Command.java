package com.fitsync.sharedkernel;

/**
 * A request to change the system, named in the imperative (e.g. {@code CompleteWorkoutCommand}).
 * <p>
 * Implement commands as records. Each command type has exactly one {@link CommandHandler}.
 * Not to be confused with the GoF Command pattern used for undo/redo in Training ({@code LogCommand}):
 * this type is a message sent through the {@link CommandDispatcher}, not an object that can be undone.
 *
 * @param <R> the type of the result the handler returns (use {@code Result<...>} for operations that can fail)
 */
public interface Command<R> {
}
