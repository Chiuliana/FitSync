package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;

/**
 * <b>State pattern – a Concrete State.</b> Invitations are out: the creator may invite more friends, and invited
 * friends may join.
 */
final class Inviting implements ChallengeState {

    /** A challenge is a competition: it needs at least two people. */
    static final int MIN_PARTICIPANTS = 2;

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.INVITING;
    }

    @Override
    public Result<Challenge> invite(Challenge challenge, UserId by, UserId friend, Instant now) {
        return challenge.addInvitation(by, friend, now);
    }

    @Override
    public Result<Challenge> join(Challenge challenge, UserId user) {
        var participant = challenge.participant(user);
        if (participant.isEmpty()) {
            return Result.failure(SocialErrors.CHALLENGE_NOT_FOUND);
        }
        if (participant.get().hasJoined()) {
            return Result.failure(SocialErrors.CHALLENGE_ALREADY_JOINED);
        }
        participant.get().join();
        return Result.success(challenge);
    }

    @Override
    public boolean withdraw(Challenge challenge, UserId user) {
        return challenge.removeParticipant(user);
    }

    @Override
    public Result<Challenge> cancel(Challenge challenge, UserId by) {
        return challenge.cancelBy(by);
    }

    /** Starts with two or more people who joined; with fewer, there is no competition and it is called off. */
    @Override
    public Result<Challenge> start(Challenge challenge, LocalDate today, Instant now) {
        if (today.isBefore(challenge.startDate())) {
            return Result.failure(SocialErrors.CHALLENGE_TOO_EARLY);
        }
        var joined = challenge.joined();
        if (joined.size() < MIN_PARTICIPANTS) {
            challenge.moveTo(new Cancelled());
            return Result.success(challenge);
        }
        challenge.moveTo(new Active());
        challenge.record(new ChallengeStarted(challenge.id(), joined, challenge.startDate(), challenge.endDate(), now));
        return Result.success(challenge);
    }

    /** On the start date the scheduled job may not have started the challenge yet; that day's workouts count too. */
    @Override
    public boolean recordWorkout(Challenge challenge, UserId user, LocalDate day) {
        return challenge.countWorkout(user, day);
    }
}
