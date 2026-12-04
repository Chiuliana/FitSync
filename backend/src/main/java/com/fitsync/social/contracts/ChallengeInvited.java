package com.fitsync.social.contracts;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Public event: a client was invited to a challenge (FR-22), for other modules (ADR 0004): the public copy of Social's
 * domain event, JDK types only. First reader: Notification ("challenge invitation", FR-24).
 */
public record ChallengeInvited(UUID challengeId, UUID creatorId, UUID invitedId, int workouts, int days,
                               LocalDate startDate, Instant occurredOn) implements DomainEvent {

    public ChallengeInvited {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        Objects.requireNonNull(creatorId, "creatorId must not be null");
        Objects.requireNonNull(invitedId, "invitedId must not be null");
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
