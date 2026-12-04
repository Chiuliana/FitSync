package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeGoal;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.time.LocalDate;

/** FR-22: create a challenge. It starts as a draft with the creator as its only participant. */
public final class CreateChallengeHandler implements CommandHandler<CreateChallengeCommand, Result<ChallengeView>> {

    private final ChallengeRepository challenges;
    private final ChallengeViews views;
    private final Clock clock;

    public CreateChallengeHandler(ChallengeRepository challenges, UserDirectory users, Clock clock) {
        this.challenges = challenges;
        this.views = new ChallengeViews(users);
        this.clock = clock;
    }

    @Override
    public Class<CreateChallengeCommand> commandType() {
        return CreateChallengeCommand.class;
    }

    @Override
    public Result<ChallengeView> handle(CreateChallengeCommand command) {
        if (command.startDate() == null) {
            return Result.failure(SocialErrors.CHALLENGE_START_MISSING);
        }
        return ChallengeGoal.workoutsInDays(command.workouts(), command.days())
                .flatMap(goal -> Challenge.create(ChallengeId.newId(), new UserId(command.userId()), goal,
                        command.startDate(), LocalDate.now(clock), clock.instant()))
                .map(challenge -> {
                    challenges.save(challenge);
                    return views.of(challenge);
                });
    }
}
