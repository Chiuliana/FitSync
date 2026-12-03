package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * The link between a coach and a client (specification, section 9: CoachClient; decision of week 5: invite and
 * accept). The coach invites, the client accepts or declines. Only an active link lets the coach assign plans, see
 * the client's progress and review their suggestions (FR-17, FR-18): the client agrees before a coach sees their
 * data.
 */
public final class CoachClient extends AggregateRoot<CoachClientId> {

    private final CoachId coachId;
    private final ClientId clientId;
    private final Instant invitedAt;
    private LinkStatus status;
    private Instant respondedAt;

    private CoachClient(CoachClientId id, CoachId coachId, ClientId clientId, LinkStatus status, Instant invitedAt,
                        Instant respondedAt) {
        super(id);
        this.coachId = Objects.requireNonNull(coachId, "coachId must not be null");
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.invitedAt = Objects.requireNonNull(invitedAt, "invitedAt must not be null");
        if ((status == LinkStatus.PENDING) != (respondedAt == null)) {
            throw new IllegalArgumentException("Only an answered link has an answer time");
        }
        this.respondedAt = respondedAt;
    }

    /** The coach invites the client; the link waits for the client's answer. */
    public static CoachClient invite(CoachClientId id, CoachId coach, ClientId client, Instant now) {
        return new CoachClient(id, coach, client, LinkStatus.PENDING, now, null);
    }

    public static CoachClient reconstitute(CoachClientId id, CoachId coach, ClientId client, LinkStatus status,
                                           Instant invitedAt, Instant respondedAt) {
        return new CoachClient(id, coach, client, status, invitedAt, respondedAt);
    }

    /** The invited client accepts: from now on the coach coaches them. */
    public Result<CoachClient> accept(Instant now) {
        return answer(LinkStatus.ACTIVE, now);
    }

    /** The invited client declines. */
    public Result<CoachClient> decline(Instant now) {
        return answer(LinkStatus.DECLINED, now);
    }

    private Result<CoachClient> answer(LinkStatus answer, Instant now) {
        if (status != LinkStatus.PENDING) {
            return Result.failure(CoachingErrors.INVITATION_ANSWERED);
        }
        status = answer;
        respondedAt = Objects.requireNonNull(now, "now must not be null");
        return Result.success(this);
    }

    public boolean isActive() {
        return status == LinkStatus.ACTIVE;
    }

    public CoachId coachId() {
        return coachId;
    }

    public ClientId clientId() {
        return clientId;
    }

    public LinkStatus status() {
        return status;
    }

    public Instant invitedAt() {
        return invitedAt;
    }

    /** When the client answered; empty while the invitation waits. */
    public Optional<Instant> respondedAt() {
        return Optional.ofNullable(respondedAt);
    }

    /** Since when the coach coaches the client (the specification's "Since"); empty unless the link is active. */
    public Optional<Instant> since() {
        return isActive() ? Optional.of(respondedAt) : Optional.empty();
    }
}
