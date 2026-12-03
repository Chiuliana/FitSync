package com.fitsync.social.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A friend request and its answer (FR-19): the requester asks, only the addressee answers. Friendship is the same in
 * both directions, so "Ana and Dan" and "Dan and Ana" are one friendship; answered requests are kept as history.
 */
public final class Friendship extends AggregateRoot<FriendshipId> {

    private final UserId requesterId;
    private final UserId addresseeId;
    private final Instant requestedAt;
    private FriendshipStatus status;
    private Instant respondedAt;

    private Friendship(FriendshipId id, UserId requesterId, UserId addresseeId, FriendshipStatus status,
                       Instant requestedAt, Instant respondedAt) {
        super(id);
        this.requesterId = Objects.requireNonNull(requesterId, "requesterId must not be null");
        this.addresseeId = Objects.requireNonNull(addresseeId, "addresseeId must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.requestedAt = Objects.requireNonNull(requestedAt, "requestedAt must not be null");
        if (requesterId.equals(addresseeId)) {
            throw new IllegalArgumentException("A friendship needs two different people");
        }
        if ((status == FriendshipStatus.PENDING) != (respondedAt == null)) {
            throw new IllegalArgumentException("Only an answered request has an answer time");
        }
        this.respondedAt = respondedAt;
    }

    /** {@code requester} asks {@code addressee} to be friends; refused when they are the same person. */
    public static Result<Friendship> request(FriendshipId id, UserId requester, UserId addressee, Instant now) {
        if (requester.equals(addressee)) {
            return Result.failure(SocialErrors.CANNOT_BEFRIEND_SELF);
        }
        return Result.success(new Friendship(id, requester, addressee, FriendshipStatus.PENDING, now, null));
    }

    public static Friendship reconstitute(FriendshipId id, UserId requester, UserId addressee,
                                          FriendshipStatus status, Instant requestedAt, Instant respondedAt) {
        return new Friendship(id, requester, addressee, status, requestedAt, respondedAt);
    }

    /** The addressee says yes. Anybody else is told there is no such request for them. */
    public Result<Friendship> accept(UserId by, Instant now) {
        return answer(by, FriendshipStatus.ACCEPTED, now);
    }

    /** The addressee says no. */
    public Result<Friendship> reject(UserId by, Instant now) {
        return answer(by, FriendshipStatus.REJECTED, now);
    }

    private Result<Friendship> answer(UserId by, FriendshipStatus answer, Instant now) {
        if (!addresseeId.equals(by)) {
            return Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND);
        }
        if (status != FriendshipStatus.PENDING) {
            return Result.failure(SocialErrors.FRIEND_REQUEST_ANSWERED);
        }
        status = answer;
        respondedAt = Objects.requireNonNull(now, "now must not be null");
        return Result.success(this);
    }

    public boolean isAccepted() {
        return status == FriendshipStatus.ACCEPTED;
    }

    /** Whether {@code user} is one of the two people. */
    public boolean involves(UserId user) {
        return requesterId.equals(user) || addresseeId.equals(user);
    }

    /** The other person, seen from {@code user}, who must be one of the two. */
    public UserId otherThan(UserId user) {
        if (!involves(user)) {
            throw new IllegalArgumentException(user + " is not part of this friendship");
        }
        return requesterId.equals(user) ? addresseeId : requesterId;
    }

    public UserId requesterId() {
        return requesterId;
    }

    public UserId addresseeId() {
        return addresseeId;
    }

    public FriendshipStatus status() {
        return status;
    }

    public Instant requestedAt() {
        return requestedAt;
    }

    /** When the addressee answered; empty while the request waits. */
    public Optional<Instant> respondedAt() {
        return Optional.ofNullable(respondedAt);
    }
}
