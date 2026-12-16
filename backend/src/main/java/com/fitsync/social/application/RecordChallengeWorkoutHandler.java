package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.time.LocalDate;

/**
 * FR-22: counts a completed workout in each challenge of the client that has started. Whether it counts is each
 * challenge's decision: not once it is over (State pattern), only for someone who joined, only between its dates.
 */
public final class RecordChallengeWorkoutHandler implements CommandHandler<RecordChallengeWorkoutCommand, Integer> {

    private final ChallengeRepository challenges;
    private final Clock clock;

    /** {@code clock} gives the time zone in which a workout's day is read. */
    public RecordChallengeWorkoutHandler(ChallengeRepository challenges, Clock clock) {
        this.challenges = challenges;
        this.clock = clock;
    }

    @Override
    public Class<RecordChallengeWorkoutCommand> commandType() {
        return RecordChallengeWorkoutCommand.class;
    }

    @Override
    public Integer handle(RecordChallengeWorkoutCommand command) {
        var user = new UserId(command.userId());
        var day = LocalDate.ofInstant(command.completedAt(), clock.getZone());
        int counted = 0;
        for (var challenge : challenges.findStartedByUserForChange(user, day)) {
            if (challenge.recordWorkout(user, day)) {
                challenges.save(challenge);
                counted++;
            }
        }
        return counted;
    }
}
