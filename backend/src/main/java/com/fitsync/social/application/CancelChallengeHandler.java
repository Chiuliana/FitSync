package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;

/** FR-22: the creator calls a challenge off; allowed only before it starts (the current state decides). */
public final class CancelChallengeHandler implements CommandHandler<CancelChallengeCommand, Result<ChallengeView>> {

    private final ChallengeActions actions;

    public CancelChallengeHandler(ChallengeRepository challenges, UserDirectory users, DomainEventDispatcher events) {
        this.actions = new ChallengeActions(challenges, users, events);
    }

    @Override
    public Class<CancelChallengeCommand> commandType() {
        return CancelChallengeCommand.class;
    }

    @Override
    public Result<ChallengeView> handle(CancelChallengeCommand command) {
        return actions.apply(command.userId(), command.challengeId(),
                challenge -> challenge.cancel(new UserId(command.userId())));
    }
}
