package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The link between a coach and a client (specification, section 9: CoachClient; decision of week 5: invite and
 * accept). The coach invites, the client accepts or declines. Only an active link lets the coach assign plans, see
 * the client's progress and review their suggestions (FR-17, FR-18): the client agrees before a coach sees their
 * data, and may take it back: either of them can end the link.
 */
public final class CoachClient extends AggregateRoot<CoachClientId> {

    private final CoachId coachId;
    private final ClientId clientId;
    private final Instant invitedAt;
    private LinkStatus status;
    private Instant respondedAt;
    private Instant endedAt;

    private CoachClient(CoachClientId id, CoachId coachId, ClientId clientId, LinkStatus status, Instant invitedAt,
                        Instant respondedAt, Instant endedAt) {
        super(id);
        this.coachId = Objects.requireNonNull(coachId, "coachId must not be null");
        this.clientId = Objects.requireNonNull(clientId, "clientId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.invitedAt = Objects.requireNonNull(invitedAt, "invitedAt must not be null");
        if ((status == LinkStatus.PENDING) != (respondedAt == null)) {
            throw new IllegalArgumentException("Only an answered link has an answer time");
        }
        if ((status == LinkStatus.ENDED) != (endedAt != null)) {
            throw new IllegalArgumentException("Only an ended link has an end time");
        }
        this.respondedAt = respondedAt;
        this.endedAt = endedAt;
    }

    /** The coach invites the client; the link waits for the client's answer. */
    public static CoachClient invite(CoachClientId id, CoachId coach, ClientId client, Instant now) {
        return new CoachClient(id, coach, client, LinkStatus.PENDING, now, null, null);
    }

    public static CoachClient reconstitute(CoachClientId id, CoachId coach, ClientId client, LinkStatus status,
                                           Instant invitedAt, Instant respondedAt, Instant endedAt) {
        return new CoachClient(id, coach, client, status, invitedAt, respondedAt, endedAt);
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

    /** The coach or the client ends the link: from now on the coach sees none of the client's data. */
    public Result<CoachClient> end(Instant now) {
        if (!isActive()) {
            return Result.failure(CoachingErrors.LINK_NOT_ACTIVE);
        }
        status = LinkStatus.ENDED;
        endedAt = Objects.requireNonNull(now, "now must not be null");
        return Result.success(this);
    }

    /**
     * The coach is no longer a coach: an active link ends, and an invitation that waits counts as declined, because
     * nobody is left to accept.
     *
     * @return whether the link changed, so the caller knows whether to save it
     */
    public boolean closeWithoutCoach(Instant now) {
        return switch (status) {
            case ACTIVE -> end(now).isSuccess();
            case PENDING -> decline(now).isSuccess();
            case DECLINED, ENDED -> false;
        };
    }

    /** Whether this person is one of the two. */
    public boolean involves(UUID person) {
        return coachId.value().equals(person) || clientId.value().equals(person);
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

    /** When the link was ended; empty unless it was. */
    public Optional<Instant> endedAt() {
        return Optional.ofNullable(endedAt);
    }

    /** Since when the coach coaches the client (the specification's "Since"); empty unless the link is active. */
    public Optional<Instant> since() {
        return isActive() ? Optional.of(respondedAt) : Optional.empty();
    }
}
