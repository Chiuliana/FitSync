package com.fitsync.social.application;

import com.fitsync.sharedkernel.Choices;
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

/** FR-19: accept or reject a friend request; only its addressee may, once (the rules are {@link Friendship}'s). */
public final class AnswerFriendRequestHandler
        implements CommandHandler<AnswerFriendRequestCommand, Result<FriendshipView>> {

    enum Answer { ACCEPT, REJECT }

    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final Clock clock;

    public AnswerFriendRequestHandler(FriendshipRepository friendships, UserDirectory users, Clock clock) {
        this.friendships = friendships;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<AnswerFriendRequestCommand> commandType() {
        return AnswerFriendRequestCommand.class;
    }

    @Override
    public Result<FriendshipView> handle(AnswerFriendRequestCommand command) {
        var me = new UserId(command.userId());
        var found = friendships.findById(new FriendshipId(command.friendshipId()));
        if (found.isEmpty()) {
            return Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND);
        }
        var request = found.get();
        return Choices.parse(Answer.class, command.answer(), SocialErrors.ANSWER_UNKNOWN)
                .flatMap(answer -> answer == Answer.ACCEPT
                        ? request.accept(me, clock.instant())
                        : request.reject(me, clock.instant()))
                .map(answered -> {
                    friendships.save(answered);
                    var friendId = answered.requesterId().value();
                    return FriendshipView.of(answered, me, users.emailsOf(Set.of(friendId)).get(friendId));
                });
    }
}
