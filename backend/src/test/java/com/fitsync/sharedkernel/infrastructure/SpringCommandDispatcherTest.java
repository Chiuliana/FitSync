package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;

class SpringCommandDispatcherTest {

    private record AddSet(int reps) implements Command<String> {
    }

    private record LogWater(int ml) implements Command<Integer> {
    }

    private record JoinChallenge(boolean challengeActive) implements Command<Result<String>> {
    }

    private static final class AddSetHandler implements CommandHandler<AddSet, String> {
        @Override
        public Class<AddSet> commandType() {
            return AddSet.class;
        }

        @Override
        public String handle(AddSet command) {
            return "added " + command.reps() + " reps";
        }
    }

    private static final class LogWaterHandler implements CommandHandler<LogWater, Integer> {
        @Override
        public Class<LogWater> commandType() {
            return LogWater.class;
        }

        @Override
        public Integer handle(LogWater command) {
            return command.ml();
        }
    }

    private static final class JoinChallengeHandler implements CommandHandler<JoinChallenge, Result<String>> {
        @Override
        public Class<JoinChallenge> commandType() {
            return JoinChallenge.class;
        }

        @Override
        public Result<String> handle(JoinChallenge command) {
            return command.challengeActive()
                    ? Result.success("joined")
                    : Result.failure("challenge.not-active", "The challenge has finished");
        }
    }

    /** Fake transaction manager: remembers whether a transaction was opened and whether it must roll back. */
    private static final class RecordingTransactions implements TransactionOperations {
        boolean opened;
        TransactionStatus lastStatus;

        @Override
        public <T> T execute(TransactionCallback<T> action) {
            opened = true;
            lastStatus = new SimpleTransactionStatus();
            return action.doInTransaction(lastStatus);
        }
    }

    private final RecordingTransactions transactions = new RecordingTransactions();

    private SpringCommandDispatcher dispatcherWith(CommandHandler<?, ?>... handlers) {
        return new SpringCommandDispatcher(List.of(handlers), transactions);
    }

    @Test
    void sendsEachCommandToItsOwnHandlerAndReturnsTheResult() {
        var dispatcher = dispatcherWith(new AddSetHandler(), new LogWaterHandler());

        String setResult = dispatcher.dispatch(new AddSet(8));
        Integer waterResult = dispatcher.dispatch(new LogWater(250));

        assertThat(setResult).isEqualTo("added 8 reps");
        assertThat(waterResult).isEqualTo(250);
    }

    @Test
    void failsClearlyWhenNoHandlerIsRegistered() {
        var dispatcher = dispatcherWith(new AddSetHandler());

        assertThatIllegalStateException()
                .isThrownBy(() -> dispatcher.dispatch(new LogWater(250)))
                .withMessageContaining("No handler registered for")
                .withMessageContaining("LogWater");
    }

    @Test
    void refusesToStartWithTwoHandlersForTheSameCommand() {
        assertThatIllegalStateException()
                .isThrownBy(() -> dispatcherWith(new AddSetHandler(), new AddSetHandler()))
                .withMessageContaining("Two handlers for")
                .withMessageContaining("AddSet");
    }

    @Test
    void runsEveryCommandInsideATransaction() {
        dispatcherWith(new AddSetHandler()).dispatch(new AddSet(8));

        assertThat(transactions.opened).isTrue();
        assertThat(transactions.lastStatus.isRollbackOnly()).isFalse();
    }

    @Test
    void rollsBackWhenTheHandlerReturnsAFailure() {
        var dispatcher = dispatcherWith(new JoinChallengeHandler());

        var result = dispatcher.dispatch(new JoinChallenge(false));

        assertThat(result.isSuccess()).isFalse();
        assertThat(transactions.lastStatus.isRollbackOnly()).isTrue();
    }

    @Test
    void runsTheCommandOnceMoreWhenASimultaneousOneStoredTheSameThingFirst() {
        var handler = new FailingHandler(new SQLException("duplicate key", "23505"), 1);

        assertThat(dispatcherWith(handler).dispatch(new AddSet(8))).isEqualTo("stored at run 2");
    }

    @Test
    void givesUpAfterTheSecondRunAndNeverRepeatsOtherFailures() {
        var duplicates = new FailingHandler(new SQLException("duplicate key", "23505"), 5);
        assertThatThrownBy(() -> dispatcherWith(duplicates).dispatch(new AddSet(8))).hasRootCauseMessage("duplicate key");
        assertThat(duplicates.runs).isEqualTo(2);

        var broken = new FailingHandler(new SQLException("value too long", "22001"), 5);
        assertThatThrownBy(() -> dispatcherWith(broken).dispatch(new AddSet(8))).hasRootCauseMessage("value too long");
        assertThat(broken.runs).isEqualTo(1);
    }

    /** Fails with the given database error the first {@code failures} times. */
    private static final class FailingHandler implements CommandHandler<AddSet, String> {
        private final SQLException error;
        private final int failures;
        private int runs;

        FailingHandler(SQLException error, int failures) {
            this.error = error;
            this.failures = failures;
        }

        @Override
        public Class<AddSet> commandType() {
            return AddSet.class;
        }

        @Override
        public String handle(AddSet command) {
            if (++runs <= failures) {
                throw new IllegalStateException(error);
            }
            return "stored at run " + runs;
        }
    }

    @Test
    void commitsWhenTheHandlerReturnsASuccess() {
        dispatcherWith(new JoinChallengeHandler()).dispatch(new JoinChallenge(true));

        assertThat(transactions.lastStatus.isRollbackOnly()).isFalse();
    }
}
