package com.fitsync.social.domain;

import java.util.Objects;

/** Works out how a viewer is related to a client: themselves, their coach, a friend, or nobody (FR-20). */
public final class RelationshipResolver {

    private final FriendshipRepository friendships;
    private final CoachDirectory coaches;
    private final BlockRepository blocks;

    public RelationshipResolver(FriendshipRepository friendships, CoachDirectory coaches, BlockRepository blocks) {
        this.friendships = Objects.requireNonNull(friendships, "friendships must not be null");
        this.coaches = Objects.requireNonNull(coaches, "coaches must not be null");
        this.blocks = Objects.requireNonNull(blocks, "blocks must not be null");
    }

    /** Without blocks (FR-19): every pair is judged by coaching and friendship only. */
    public RelationshipResolver(FriendshipRepository friendships, CoachDirectory coaches) {
        this(friendships, coaches, BlockRepository.NONE);
    }

    /** How {@code viewer} is related to {@code owner}, the client whose data is asked for. */
    public Relationship between(UserId viewer, UserId owner) {
        if (viewer.equals(owner)) {
            return Relationship.SELF;
        }
        if (blocks.eitherWay(viewer, owner)) {
            return Relationship.STRANGER;                               // a block outweighs everything else
        }
        if (coaches.isCoachOf(viewer, owner)) {
            return Relationship.COACH;
        }
        var friends = friendships.findLiveBetween(viewer, owner).filter(Friendship::isAccepted).isPresent();
        return friends ? Relationship.FRIEND : Relationship.STRANGER;
    }
}
