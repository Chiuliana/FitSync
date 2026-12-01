package com.fitsync.sharedkernel.infrastructure;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;

/** Events used only by the dispatcher tests; real events live in each module's contracts package. */
final class TestEvents {

    record WorkoutCompleted(String sessionId, Instant occurredOn) implements DomainEvent {
        WorkoutCompleted(String sessionId) {
            this(sessionId, Instant.now());
        }
    }

    record BodyWeightLogged(double kg, Instant occurredOn) implements DomainEvent {
        BodyWeightLogged(double kg) {
            this(kg, Instant.now());
        }
    }

    private TestEvents() {
    }
}
