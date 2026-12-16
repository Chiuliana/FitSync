package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;

/** A user who already had a profile chose another goal (FR-03). The first goal is not a change. */
public record GoalChanged(UserId userId, Goal goal, Instant occurredOn) implements DomainEvent {
}
