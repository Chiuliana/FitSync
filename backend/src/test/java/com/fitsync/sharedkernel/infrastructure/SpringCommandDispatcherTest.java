package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandHandler;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpringCommandDispatcherTest {

    private record AddSet(int reps) implements Command<String> {
    }

    private record LogWater(int ml) implements Command<Integer> {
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

    @Test
    void sendsEachCommandToItsOwnHandlerAndReturnsTheResult() {
        var dispatcher = new SpringCommandDispatcher(List.of(new AddSetHandler(), new LogWaterHandler()));

        String setResult = dispatcher.dispatch(new AddSet(8));
        Integer waterResult = dispatcher.dispatch(new LogWater(250));

        assertThat(setResult).isEqualTo("added 8 reps");
        assertThat(waterResult).isEqualTo(250);
    }

    @Test
    void failsClearlyWhenNoHandlerIsRegistered() {
        var dispatcher = new SpringCommandDispatcher(List.of(new AddSetHandler()));

        assertThatIllegalStateException()
                .isThrownBy(() -> dispatcher.dispatch(new LogWater(250)))
                .withMessageContaining("No handler registered for")
                .withMessageContaining("LogWater");
    }

    @Test
    void refusesToStartWithTwoHandlersForTheSameCommand() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new SpringCommandDispatcher(List.of(new AddSetHandler(), new AddSetHandler())))
                .withMessageContaining("Two handlers for")
                .withMessageContaining("AddSet");
    }
}
