package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-19: a block, in either direction, makes friends and even a coach strangers to each other. */
class RelationshipBlockTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private final SocialFakes.Friendships friendships = new SocialFakes.Friendships();

    private BlockRepository blocked(UserId blocker, UserId blockedUser) {
        return new BlockRepository() {
            @Override
            public void save(Block block) {
            }

            @Override
            public boolean delete(UserId one, UserId other) {
                return false;
            }

            @Override
            public boolean eitherWay(UserId one, UserId other) {
                return (one.equals(blocker) && other.equals(blockedUser)) || (one.equals(blockedUser) && other.equals(blocker));
            }

            @Override
            public List<Block> findByBlocker(UserId user) {
                return List.of(new Block(blocker, blockedUser, NOW));
            }
        };
    }

    @Test
    void aBlockOutweighsFriendshipAndCoachingInBothDirections() {
        var friendship = Friendship.request(FriendshipId.newId(), ANA, DAN, NOW).orElseThrow();
        friendship.accept(DAN, NOW);
        friendships.save(friendship);
        CoachDirectory danCoachesAna = (coach, client) -> coach.equals(DAN) && client.equals(ANA);

        var resolver = new RelationshipResolver(friendships, danCoachesAna, blocked(ANA, DAN));

        assertThat(resolver.between(DAN, ANA)).isEqualTo(Relationship.STRANGER);
        assertThat(resolver.between(ANA, DAN)).isEqualTo(Relationship.STRANGER);
        assertThat(resolver.between(ANA, ANA)).isEqualTo(Relationship.SELF);
        assertThat(new RelationshipResolver(friendships, danCoachesAna, NoBlocks.INSTANCE).between(DAN, ANA)).isEqualTo(Relationship.COACH);
    }
}
