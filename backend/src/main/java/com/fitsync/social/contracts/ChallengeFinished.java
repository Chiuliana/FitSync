package com.fitsync.social.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a challenge ended (FR-22), for other modules (ADR 0004): the public copy of Social's domain event,
 * JDK types only. First reader: Notification ("challenge finished", FR-24).
 *
 * @param participants every person who joined
 * @param achievers    those who reached the goal
 */
public record ChallengeFinished(UUID challengeId, List<UUID> participants, List<UUID> achievers, Instant occurredOn)
        implements DomainEvent {

    public ChallengeFinished {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        participants = List.copyOf(participants);
        achievers = List.copyOf(achievers);
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
