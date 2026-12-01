package com.fitsync.sharedkernel;

import java.time.Instant;

/**
 * Something that happened in the domain, named in the past tense (e.g. {@code WorkoutCompleted}).
 * <p>
 * Events are immutable facts: implement them as records. Events that other modules may react to
 * live in the publishing module's {@code contracts} package (see ADR 0004).
 */
public interface DomainEvent {

    /** When the event happened. */
    Instant occurredOn();
}
