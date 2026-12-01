package com.fitsync.sharedkernel;

/**
 * Executes one type of {@link Command}: one use case of the application layer.
 *
 * @param <C> the command type handled
 * @param <R> the result type returned
 */
public interface CommandHandler<C extends Command<R>, R> {

    /** The command type this handler executes; used by the dispatcher to find the handler. */
    Class<C> commandType();

    R handle(C command);
}
