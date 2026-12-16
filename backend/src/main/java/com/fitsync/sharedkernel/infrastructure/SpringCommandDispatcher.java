package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
 * <p>
 * <b>The same thing twice at once.</b> Two simultaneous commands can both find that something does not exist yet and
 * both insert it; a unique constraint then stops the second one. Its transaction is undone and the command runs
 * once more: now the handler sees what the first one stored, and gives its own answer ("already registered") or
 * updates it. A command sent from inside another transaction is not repeated, because that transaction is lost.
 */
@Component
class SpringCommandDispatcher implements CommandDispatcher {

    private static final Logger log = LoggerFactory.getLogger(SpringCommandDispatcher.class);

    /** The SQL standard's code for a broken unique constraint. */
    private static final String UNIQUE_VIOLATION = "23505";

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
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            return run(handler, command);
        }
        try {
            return run(handler, command);
        } catch (RuntimeException failure) {
            if (!isDuplicate(failure)) {
                throw failure;
            }
            log.info("{} met a simultaneous one; running it once more", command.getClass().getSimpleName());
            return run(handler, command);
        }
    }

    private <R> R run(CommandHandler<Command<R>, R> handler, Command<R> command) {
        return transactions.execute(status -> {
            R outcome = handler.handle(command);
            if (outcome instanceof Result.Failure<?>) {
                status.setRollbackOnly();
            }
            return outcome;
        });
    }

    /** Whether a unique constraint refused the change, whichever library reported it. */
    private static boolean isDuplicate(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
