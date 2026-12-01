package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.CommandHandler;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Implements {@link CommandDispatcher}: finds the single handler registered for a command's type.
 * <p>
 * The table "command type → handler" is built once, at startup, from all handler beans.
 * Two handlers for the same command type are a programming error, so the application refuses to start.
 */
@Component
class SpringCommandDispatcher implements CommandDispatcher {

    private final Map<Class<?>, CommandHandler<?, ?>> handlersByCommandType = new HashMap<>();

    SpringCommandDispatcher(List<CommandHandler<?, ?>> handlers) {
        for (CommandHandler<?, ?> handler : handlers) {
            CommandHandler<?, ?> previous = handlersByCommandType.putIfAbsent(handler.commandType(), handler);
            if (previous != null) {
                throw new IllegalStateException("Two handlers for " + handler.commandType().getName() + ": "
                        + previous.getClass().getName() + " and " + handler.getClass().getName());
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked") // safe: the table only maps a command type to a handler of that same type
    public <R> R dispatch(Command<R> command) {
        Objects.requireNonNull(command, "command must not be null");
        var handler = (CommandHandler<Command<R>, R>) handlersByCommandType.get(command.getClass());
        if (handler == null) {
            throw new IllegalStateException("No handler registered for " + command.getClass().getName());
        }
        return handler.handle(command);
    }
}
