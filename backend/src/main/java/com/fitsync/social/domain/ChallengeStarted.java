package com.fitsync.social.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Domain event: a challenge started (FR-22; specification, section 4: Social publishes {@code ChallengeStarted}).
 * No module reacts yet; the {@code social.contracts} copy is added when Notification needs it (week 7, ADR 0004).
 *
 * @param participants the people who joined
 */
public record ChallengeStarted(ChallengeId challengeId, List<UserId> participants, LocalDate startDate,
                               LocalDate endDate, Instant occurredOn) implements DomainEvent {

    public ChallengeStarted {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        participants = List.copyOf(participants);
        Objects.requireNonNull(startDate, "startDate must not be null");
        Objects.requireNonNull(endDate, "endDate must not be null");
        Objects.requireNonNull(occurredOn, "occurredOn must not be null");
    }
}
