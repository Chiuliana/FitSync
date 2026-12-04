package com.fitsync.training.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain event: a client beat one of their personal records (FR-08). Notification will tell the client
 * ("New PR!", FR-24); like {@link WorkoutCompleted}, it gets a public {@code training.contracts} copy when that
 * module is built (week 7).
 *
 * @param previous the record that was beaten
 * @param achieved the new record
 * @param sessionId the completed workout in which it was achieved
 */
public record PersonalRecordAchieved(ClientId clientId, ExerciseId exerciseId, RecordKind kind, RecordValue previous,
                                     RecordValue achieved, WorkoutSessionId sessionId, Instant occurredOn)
        implements DomainEvent {

    public PersonalRecordAchieved {
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(previous, "previous must not be null");
        Objects.requireNonNull(achieved, "achieved must not be null");
        Objects.requireNonNull(sessionId, "sessionId must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
