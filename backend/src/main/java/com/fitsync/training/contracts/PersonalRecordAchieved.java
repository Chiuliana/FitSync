package com.fitsync.training.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a client beat a personal record (FR-08), for other modules (ADR 0004): the public copy of Training's
 * domain event, JDK types only. First reader: Notification ("new personal record", FR-24).
 *
 * @param previousKg the record that was beaten
 * @param achievedKg the new record
 */
public record PersonalRecordAchieved(UUID clientId, UUID exerciseId, String kind, BigDecimal previousKg,
                                     BigDecimal achievedKg, Instant occurredOn) implements DomainEvent {

    public PersonalRecordAchieved {
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(previousKg, "previousKg must not be null");
        Objects.requireNonNull(achievedKg, "achievedKg must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
