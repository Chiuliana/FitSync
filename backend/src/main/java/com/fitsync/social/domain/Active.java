package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;

/**
 * <b>State pattern – a Concrete State.</b> Under way: the only stage in which workouts count. Nobody can be invited,
 * join or call it off any more; it ends when its end date has passed.
 */
final class Active implements ChallengeState {

    @Override
    public ChallengeStatus status() {
        return ChallengeStatus.ACTIVE;
    }

    /** Counts a workout of someone who joined, done between the start and the end date (both included). */
    @Override
    public boolean recordWorkout(Challenge challenge, UserId user, LocalDate day) {
        if (day.isBefore(challenge.startDate()) || day.isAfter(challenge.endDate())) {
            return false;
        }
        var participant = challenge.participant(user).filter(ChallengeParticipant::hasJoined);
        participant.ifPresent(ChallengeParticipant::countWorkout);
        return participant.isPresent();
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
