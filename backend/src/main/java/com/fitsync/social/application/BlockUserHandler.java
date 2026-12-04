package com.fitsync.social.application;

import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Block;
import com.fitsync.social.domain.BlockRepository;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.util.Set;

/**
 * Blocks or unblocks a client (FR-19). Blocking ends the friendship, or the request waiting between the two, so it
 * also leaves the friends list of the other person. Lifting a block does not bring the friendship back.
 */
public final class BlockUserHandler implements CommandHandler<BlockUserCommand, Result<Boolean>> {

    private final BlockRepository blocks;
    private final FriendshipRepository friendships;
    private final UserDirectory users;
    private final Clock clock;

    public BlockUserHandler(BlockRepository blocks, FriendshipRepository friendships, UserDirectory users, Clock clock) {
        this.blocks = blocks;
        this.friendships = friendships;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<BlockUserCommand> commandType() {
        return BlockUserCommand.class;
    }

    @Override
    public Result<Boolean> handle(BlockUserCommand command) {
        var me = new UserId(command.userId());
        var other = new UserId(command.otherId());
        if (me.equals(other)) {
            return Result.failure(SocialErrors.BLOCK_SELF);
        }
        if (!command.block()) {
            return blocks.delete(me, other) ? Result.success(false) : Result.failure(SocialErrors.BLOCK_NOT_FOUND);
        }
        if (!users.emailsOf(Set.of(other.value())).containsKey(other.value())) {
            return Result.failure(SocialErrors.USER_NOT_FOUND);
        }
        friendships.findLiveBetween(me, other).ifPresent(friendship -> friendships.delete(friendship.id()));
        blocks.save(new Block(me, other, clock.instant()));
        return Result.success(true);
    }
}
