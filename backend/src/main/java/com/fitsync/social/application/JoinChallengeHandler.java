package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;

/** FR-22: an invited client joins; allowed only while invitations are open (the current state decides). */
public final class JoinChallengeHandler implements CommandHandler<JoinChallengeCommand, Result<ChallengeView>> {

    private final ChallengeActions actions;

    public JoinChallengeHandler(ChallengeRepository challenges, UserDirectory users, DomainEventDispatcher events) {
        this.actions = new ChallengeActions(challenges, users, events);
    }

    @Override
    public Class<JoinChallengeCommand> commandType() {
        return JoinChallengeCommand.class;
    }

    @Override
    public Result<ChallengeView> handle(JoinChallengeCommand command) {
        return actions.apply(command.userId(), command.challengeId(),
                challenge -> challenge.join(new UserId(command.userId())));
    }
}
