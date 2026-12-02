package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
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
    void commitsWhenTheHandlerReturnsASuccess() {
        dispatcherWith(new JoinChallengeHandler()).dispatch(new JoinChallenge(true));

        assertThat(transactions.lastStatus.isRollbackOnly()).isFalse();
    }
}
