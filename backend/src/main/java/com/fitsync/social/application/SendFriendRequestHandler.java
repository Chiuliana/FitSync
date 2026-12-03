package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.util.Set;

/**
 * FR-19: send a friend request by email. Refused for an unknown email, for oneself, and when the two are already
 * friends or a request between them, in either direction, waits for an answer.
 */
public final class SendFriendRequestHandler implements CommandHandler<SendFriendRequestCommand, Result<FriendshipView>> {

    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final Clock clock;

    public SendFriendRequestHandler(FriendshipRepository friendships, UserDirectory users, Clock clock) {
        this.friendships = friendships;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<SendFriendRequestCommand> commandType() {
        return SendFriendRequestCommand.class;
    }

    @Override
    public Result<FriendshipView> handle(SendFriendRequestCommand command) {
        var me = new UserId(command.userId());
        var friend = users.findClientByEmail(command.email());
        if (friend.isEmpty()) {
            return Result.failure(SocialErrors.USER_NOT_FOUND);
        }
        if (!friend.get().equals(me) && friendships.findLiveBetween(me, friend.get()).isPresent()) {
            return Result.failure(SocialErrors.FRIENDSHIP_EXISTS);
        }
        return Friendship.request(FriendshipId.newId(), me, friend.get(), clock.instant())
                .map(request -> {
                    friendships.save(request);
                    var friendId = friend.get().value();
                    return FriendshipView.of(request, me, users.emailsOf(Set.of(friendId)).get(friendId));
                });
    }
}
