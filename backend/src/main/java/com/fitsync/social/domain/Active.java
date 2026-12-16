package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;

/**
 * <b>State pattern – a Concrete State.</b> Under way: workouts count, and nobody can be invited, join or
 * call it off any more; it ends when its end date has passed.
 */
final class Active implements ChallengeState {

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.ACTIVE;
    }

    /** Counts a workout of someone who joined, done between the start and the end date (both included). */
    @Override
    public boolean recordWorkout(Challenge challenge, UserId user, LocalDate day) {
        return challenge.countWorkout(user, day);
    }

    @Override
    public Result<Challenge> finish(Challenge challenge, LocalDate today, Instant now) {
        if (!today.isAfter(challenge.endDate())) {
            return Result.failure(SocialErrors.CHALLENGE_TOO_EARLY);
        }
        challenge.moveTo(new Finished());
        challenge.record(new ChallengeFinished(challenge.id(), challenge.joined(), challenge.achievers(), now));
        return Result.success(challenge);
    }
}
