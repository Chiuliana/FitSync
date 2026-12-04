package com.fitsync.social.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain event: the creator invited a friend to a challenge (FR-22). Notification tells the friend (FR-24, "challenge
 * invitation") through the public {@code social.contracts} copy.
 */
public record ChallengeInvited(ChallengeId challengeId, UserId creatorId, UserId invitedId, ChallengeGoal goal,
                               LocalDate startDate, Instant occurredOn) implements DomainEvent {

    public ChallengeInvited {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        Objects.requireNonNull(creatorId, "creatorId must not be null");
        Objects.requireNonNull(invitedId, "invitedId must not be null");
        Objects.requireNonNull(goal, "goal must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
