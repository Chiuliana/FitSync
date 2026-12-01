package com.fitsync.sharedkernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainEventDispatcherTest {

    private record SetAdded(int reps, Instant occurredOn) implements DomainEvent {
    }

    @Test
    void dispatchAllSendsEveryEventInOrder() {
        // An aggregate usually records several events; the application layer dispatches them all at once.
        List<DomainEvent> dispatched = new ArrayList<>();
        DomainEventDispatcher dispatcher = dispatched::add;
        var first = new SetAdded(8, Instant.now());
        var second = new SetAdded(6, Instant.now());

        dispatcher.dispatchAll(List.of(first, second));

        assertThat(dispatched).containsExactly(first, second);
    }
}
