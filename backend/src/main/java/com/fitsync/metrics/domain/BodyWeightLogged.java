package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain event: a client logged or corrected their weight for a day (FR-14; specification, section 4: Body Metrics
 * publishes {@code BodyWeightLogged}).
 * <p>
 * It is handed to the {@code DomainEventDispatcher}, so any observer can react without this module knowing it
 * (Observer, pattern 11). No module reacts yet. Following ADR 0004 and the way Training publishes
 * {@code WorkoutCompleted}, the {@code metrics.contracts} copy is added when the first other module needs it (the
 * dashboard and reports, weeks 6–7), so the contract is shaped by a real reader.
 *
 * @param occurredOn when the weight was logged
 */
public record BodyWeightLogged(BodyWeightId weighInId, ClientId clientId, WeighInDate date, Kilograms weight,
                               Instant occurredOn) implements DomainEvent {

    public BodyWeightLogged {
        Objects.requireNonNull(weighInId, "weighInId must not be null");
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(weight, "weight must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
