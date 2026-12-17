package com.fitsync.social.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * <b>State pattern – the Context.</b> A challenge between friends (FR-22), e.g. "12 workouts in 30 days" from a start
 * date. What may happen to it depends on its stage, so each action is handed to its current {@link ChallengeState},
 * which holds that stage's rules and moves the challenge on.
 * <p>
 * The creator takes part from the start; they invite friends, who join while invitations are open. Workouts count
 * from the start date to the end date (both included), until the challenge is over.
 */
public final class Challenge extends AggregateRoot<ChallengeId> {

    private final UserId creatorId;
    private final ChallengeGoal goal;
    private final LocalDate startDate;
    private final Instant createdAt;
    private final Map<UserId, ChallengeParticipant> participants = new LinkedHashMap<>();
    private ChallengeState state;

    private Challenge(ChallengeId id, UserId creatorId, ChallengeGoal goal, LocalDate startDate, Instant createdAt,
                      ChallengeState state, List<ChallengeParticipant> participants) {
        super(id);
        this.creatorId = Objects.requireNonNull(creatorId, "creatorId must not be null");
        this.goal = Objects.requireNonNull(goal, "goal must not be null");
        this.startDate = Objects.requireNonNull(startDate, "startDate must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.state = Objects.requireNonNull(state, "state must not be null");
        for (ChallengeParticipant participant : participants) {
            if (this.participants.put(participant.userId(), participant) != null) {
                throw new IllegalArgumentException("A person takes part only once: " + participant.userId());
            }
        }
        var creator = this.participants.get(creatorId);
        if (creator == null || !creator.hasJoined()) {
            throw new IllegalArgumentException("The creator always takes part");
        }
    }

    /**
     * {@code creator} sets up a challenge starting on {@code startDate}, which may not be in the past. It starts as a
     * draft with the creator as its only participant.
     */
    public static Result<Challenge> create(ChallengeId id, UserId creator, ChallengeGoal goal, LocalDate startDate,
                                           LocalDate today, Instant now) {
        if (startDate.isBefore(today)) {
            return Result.failure(SocialErrors.CHALLENGE_START_IN_PAST);
        }
        return Result.success(new Challenge(id, creator, goal, startDate, now, new Draft(),
                List.of(ChallengeParticipant.joined(creator))));
    }

    public static Challenge reconstitute(ChallengeId id, UserId creator, ChallengeGoal goal, LocalDate startDate,
                                         Instant createdAt, ChallengeStatus status,
                                         List<ChallengeParticipant> participants) {
        return new Challenge(id, creator, goal, startDate, createdAt, status.toState(), participants);
    }

    // ---- the actions: each one is handed to the current state ----

    /** The creator invites a friend (that they are friends is checked by the use case); records ChallengeInvited. */
    public Result<Challenge> invite(UserId by, UserId friend, Instant now) {
        return state.invite(this, by, friend, now);
    }

    /** An invited person joins. */
    public Result<Challenge> join(UserId user) {
        return state.join(this, user);
    }

    /**
     * One of the two, {@code user} and the creator, blocked the other (FR-19): {@code user} loses their place while the
     * challenge has not started. Returns whether they lost one.
     */
    public boolean withdraw(UserId user) {
        return state.withdraw(this, user);
    }

    /** The creator calls the challenge off. */
    public Result<Challenge> cancel(UserId by) {
        return state.cancel(this, by);
    }

    /** The start date arrived: the challenge starts, or is called off when too few people joined. */
    public Result<Challenge> start(LocalDate today, Instant now) {
        return state.start(this, today, now);
    }

    /** The end date passed: the challenge finishes and its results are final. */
    public Result<Challenge> finish(LocalDate today, Instant now) {
        return state.finish(this, today, now);
    }

    /** A person completed a workout on {@code day}; returns whether it counted for this challenge. */
    public boolean recordWorkout(UserId user, LocalDate day) {
        return state.recordWorkout(this, user, day);
    }

    /**
     * {@code user} deleted their account (FR-30), so their place goes, whatever the stage: this is not a move in the
     * challenge, and no state may refuse it. The creator cannot leave; their challenges are deleted with them.
     */
    public void removeDeletedUser(UserId user) {
        removeParticipant(user);
    }

    // ---- used by the states ----

    void moveTo(ChallengeState next) {
        state = Objects.requireNonNull(next, "next must not be null");
    }

    void record(DomainEvent event) {
        registerEvent(event);
    }

    /** Takes the person out; the creator cannot leave. Returns whether they were in. */
    boolean removeParticipant(UserId user) {
        if (creatorId.equals(user)) {
            throw new IllegalArgumentException("The creator always takes part");
        }
        return participants.remove(user) != null;
    }

    /** The checks every invitation needs, whatever the stage that allows it. */
    Result<Challenge> addInvitation(UserId by, UserId friend, Instant now) {
        if (!creatorId.equals(by)) {
            return Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR);
        }
        if (friend.equals(by)) {
            return Result.failure(SocialErrors.CHALLENGE_INVITE_SELF);
        }
        if (participants.containsKey(friend)) {
            return Result.failure(SocialErrors.CHALLENGE_ALREADY_INVITED);
        }
        participants.put(friend, ChallengeParticipant.invited(friend));
        registerEvent(new ChallengeInvited(id(), creatorId, friend, goal, startDate, now));
        return Result.success(this);
    }

    Result<Challenge> cancelBy(UserId by) {
        if (!creatorId.equals(by)) {
            return Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR);
        }
        moveTo(new Cancelled());
        return Result.success(this);
    }

    /** Counts a workout of someone who joined, done between the start and the end date (both included). */
    boolean countWorkout(UserId user, LocalDate day) {
        if (day.isBefore(startDate) || day.isAfter(endDate())) {
            return false;
        }
        var joined = participant(user).filter(ChallengeParticipant::hasJoined);
        joined.ifPresent(ChallengeParticipant::countWorkout);
        return joined.isPresent();
    }

    Optional<ChallengeParticipant> participant(UserId user) {
        return Optional.ofNullable(participants.get(user));
    }

    /** The people who joined, the creator first. */
    List<UserId> joined() {
        return participants.values().stream().filter(ChallengeParticipant::hasJoined)
                .map(ChallengeParticipant::userId).toList();
    }

    /** The people who reached the goal. */
    List<UserId> achievers() {
        return participants.values().stream().filter(p -> p.reached(goal)).map(ChallengeParticipant::userId).toList();
    }

    // ---- reading ----

    public ChallengeStatus status() {
        return state.status();
    }

    /** Whether {@code user} was invited or joined. */
    public boolean involves(UserId user) {
        return participants.containsKey(user);
    }

    public UserId creatorId() {
        return creatorId;
    }

    public ChallengeGoal goal() {
        return goal;
    }

    public LocalDate startDate() {
        return startDate;
    }

    /** The last day of the challenge: {@code days} days including the start date. */
    public LocalDate endDate() {
        return startDate.plusDays(goal.days() - 1L);
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** Everybody invited or joined, the creator first, in the order they were invited. */
    public List<ChallengeParticipant> participants() {
        return List.copyOf(participants.values());
    }
}
