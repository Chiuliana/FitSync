package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;

/**
 * FR-22: the creator invites a friend. Only an accepted friend may be invited (checked here, because it needs the
 * friendships); whether invitations are still open is the challenge's current state's decision.
 */
public final class InviteToChallengeHandler
        implements CommandHandler<InviteToChallengeCommand, Result<ChallengeView>> {

    private final ChallengeActions actions;
    private final FriendshipRepository friendships;
    private final Clock clock;

    public InviteToChallengeHandler(ChallengeRepository challenges, FriendshipRepository friendships,
                                    UserDirectory users, DomainEventDispatcher events, Clock clock) {
        this.actions = new ChallengeActions(challenges, users, events);
        this.friendships = friendships;
        this.clock = clock;
    }

    @Override
    public Class<InviteToChallengeCommand> commandType() {
        return InviteToChallengeCommand.class;
    }

    @Override
    public Result<ChallengeView> handle(InviteToChallengeCommand command) {
        if (command.friendId() == null) {
            return Result.failure(SocialErrors.CHALLENGE_NOT_FRIEND);
        }
        var me = new UserId(command.userId());
        var friend = new UserId(command.friendId());
        return actions.apply(command.userId(), command.challengeId(), challenge -> {
            var friends = friendships.findLiveBetween(me, friend).filter(Friendship::isAccepted).isPresent();
            if (!friends && !friend.equals(me)) {
                return Result.failure(SocialErrors.CHALLENGE_NOT_FRIEND);
            }
            return challenge.invite(me, friend, clock.instant());
        });
    }
}
