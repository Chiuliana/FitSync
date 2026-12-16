package com.fitsync.identity.contracts;

import com.fitsync.sharedkernel.PublicEvent;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a user chose another goal (FR-03), for other modules (ADR 0004). First reader: Nutrition, which
 * recalculates the daily target, so both halves of the goal family (pattern 4) follow the same goal.
 *
 * @param goal the new goal: {@code CUT}, {@code BULK} or {@code MAINTAIN}
 */
public record GoalChanged(UUID userId, String goal, Instant occurredOn) implements PublicEvent {

    public GoalChanged {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(goal, "goal must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
