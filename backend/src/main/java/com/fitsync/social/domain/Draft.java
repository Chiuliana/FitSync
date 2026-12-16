package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;

/** <b>State pattern – a Concrete State.</b> Just created: only the creator is in. The first invitation opens it. */
final class Draft implements ChallengeState {

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.DRAFT;
    }

    @Override
    public Result<Challenge> invite(Challenge challenge, UserId by, UserId friend, Instant now) {
        return challenge.addInvitation(by, friend, now).map(invited -> {
            invited.moveTo(new Inviting());
            return invited;
        });
    }

    @Override
    public Result<Challenge> cancel(Challenge challenge, UserId by) {
        return challenge.cancelBy(by);
    }

    /** Nobody was ever invited: there is nobody to compete with, so the challenge is called off. */
    @Override
    public Result<Challenge> start(Challenge challenge, LocalDate today, Instant now) {
        if (today.isBefore(challenge.startDate())) {
            return Result.failure(SocialErrors.CHALLENGE_TOO_EARLY);
        }
        challenge.moveTo(new Cancelled());
        return Result.success(challenge);
    }

    /** On the start date the scheduled job may not have started the challenge yet; that day's workouts count too. */
    @Override
    public boolean recordWorkout(Challenge challenge, UserId user, LocalDate day) {
        return challenge.countWorkout(user, day);
    }
}
