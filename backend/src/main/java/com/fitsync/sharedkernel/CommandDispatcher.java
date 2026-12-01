package com.fitsync.sharedkernel;

/**
 * Sends a {@link Command} to its single {@link CommandHandler} and returns the handler's result.
 * <p>
 * Controllers depend on this interface instead of on each handler, so every use case enters the
 * application layer through one place (where logging or validation can later be added once).
 */
public interface CommandDispatcher {

    <R> R dispatch(Command<R> command);
}
