package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Implements {@link CommandDispatcher}: finds the single handler registered for a command's type and runs it
 * inside a database transaction.
 * <p>
 * The table "command type → handler" is built once, at startup, from all handler beans.
 * Two handlers for the same command type are a programming error, so the application refuses to start.
 * <p>
 * Transactions live here, not on the handlers, because handlers belong to the application layer and may not
 * use Spring's {@code @Transactional}. Every command is "all or nothing": the transaction rolls back when the
 * handler throws, and also when it returns a {@link Result.Failure}, so a use case that fails halfway never
 * leaves partial changes behind.
 */
@Component
class SpringCommandDispatcher implements CommandDispatcher {

    private final Map<Class<?>, CommandHandler<?, ?>> handlersByCommandType = new HashMap<>();
    private final TransactionOperations transactions;

    SpringCommandDispatcher(List<CommandHandler<?, ?>> handlers, TransactionOperations transactions) {
        this.transactions = Objects.requireNonNull(transactions, "transactions must not be null");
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
        return transactions.execute(status -> {
            R outcome = handler.handle(command);
            if (outcome instanceof Result.Failure<?>) {
                status.setRollbackOnly();
            }
            return outcome;
        });
    }
}
