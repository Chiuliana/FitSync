package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain event: the calories a client logged for a day reached their daily target (FR-12; specification, section 4:
 * Nutrition publishes {@code DailyTargetReached}). It happens at most once per client and day: when a meal takes the
 * day from below the target to the target or above (see {@link DailyTarget#reachedBy}).
 * <p>
 * It is handed to the {@code DomainEventDispatcher}, so any observer can react without this module knowing it
 * (Observer, pattern 11). No module reacts yet. Following ADR 0004, like {@code BodyWeightLogged} and
 * {@code WorkoutCompleted}, the {@code nutrition.contracts} copy is added when the first other module needs it.
 *
 * @param targetKcal the daily calorie target
 * @param eatenKcal  the day's calories after the meal, rounded to whole kcal as the day summary shows them
 * @param occurredOn when the meal that reached the target was logged
 */
public record DailyTargetReached(ClientId clientId, LogDate date, int targetKcal, int eatenKcal, Instant occurredOn)
        implements DomainEvent {

    public DailyTargetReached {
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
        if (eatenKcal < targetKcal) {
            throw new IllegalArgumentException("a target is reached only when the calories are at least the target");
        }
    }
}
