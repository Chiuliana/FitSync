package com.fitsync.training.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: the engine proposed the client's next target on an exercise (FR-09), for other modules (ADR 0004):
 * the public copy of Training's domain event, JDK types only. First reader: Notification (FR-24).
 *
 * @param reason why this target, e.g. INCREASE or DELOAD
 */
public record ProgressionSuggested(UUID suggestionId, UUID clientId, UUID exerciseId, BigDecimal weightKg, int reps,
                                   String reason, Instant occurredOn) implements DomainEvent {

    public ProgressionSuggested {
        Objects.requireNonNull(suggestionId, "suggestionId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        Objects.requireNonNull(weightKg, "weightKg must not be null");
        Objects.requireNonNull(reason, "reason must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
