package com.fitsync.social.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Domain event: a challenge reached its end date (FR-22; specification, section 4: Social publishes
 * {@code ChallengeFinished}). The {@code social.contracts} copy is added when Notification needs it (week 7).
 *
 * @param participants every person who joined
 * @param achievers    those who reached the goal
 */
public record ChallengeFinished(ChallengeId challengeId, List<UserId> participants, List<UserId> achievers,
                                Instant occurredOn) implements DomainEvent {

    public ChallengeFinished {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        participants = List.copyOf(participants);
        achievers = List.copyOf(achievers);
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
