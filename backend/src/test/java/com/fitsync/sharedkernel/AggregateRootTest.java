package com.fitsync.sharedkernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AggregateRootTest {

    private record SetAdded(int reps, Instant occurredOn) implements DomainEvent {
    }

    private record SessionCompleted(Instant occurredOn) implements DomainEvent {
    }

    /** A tiny aggregate that records events from its own methods, as real aggregates will. */
    private static final class Session extends AggregateRoot<String> {
        Session(String id) {
            super(id);
        }

        void addSet(int reps) {
            registerEvent(new SetAdded(reps, Instant.now()));
        }

        void complete() {
            registerEvent(new SessionCompleted(Instant.now()));
        }
    }

    @Test
    void recordsEventsInTheOrderTheyHappened() {
        var session = new Session("s-1");
        session.addSet(8);
        session.complete();

        assertThat(session.pullDomainEvents())
                .extracting(event -> event.getClass().getSimpleName())
                .containsExactly("SetAdded", "SessionCompleted");
    }

    @Test
    void pullingEventsClearsThemSoEachEventIsPublishedOnlyOnce() {
        var session = new Session("s-1");
        session.complete();

        session.pullDomainEvents();

        assertThat(session.pullDomainEvents()).isEmpty();
    }
}
