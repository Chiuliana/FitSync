package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-20: who the viewer is to the client. */
class RelationshipResolverTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());
    private static final UserId MARIA = new UserId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final SocialFakes.Friendships friendships = new SocialFakes.Friendships();
    private final SocialFakes.Coaches coaches = new SocialFakes.Coaches();
    private final RelationshipResolver resolver = new RelationshipResolver(friendships, coaches, NoBlocks.INSTANCE);

    @Test
    void aClientIsThemselves() {
        assertThat(resolver.between(ANA, ANA)).isEqualTo(Relationship.SELF);
    }

    @Test
    void theActiveCoachIsTheCoach() {
        coaches.link(MARIA, ANA);

        assertThat(resolver.between(MARIA, ANA)).isEqualTo(Relationship.COACH);
        assertThat(resolver.between(ANA, MARIA)).isEqualTo(Relationship.STRANGER);    // not the other way round
    }

    @Test
    void onlyAnAcceptedFriendshipMakesFriendsInEitherDirection() {
        var request = Friendship.request(FriendshipId.newId(), ANA, DAN, NOW).orElseThrow();
        friendships.save(request);
        assertThat(resolver.between(DAN, ANA)).isEqualTo(Relationship.STRANGER);      // still waiting

        request.accept(DAN, NOW).orElseThrow();
        assertThat(resolver.between(DAN, ANA)).isEqualTo(Relationship.FRIEND);
        assertThat(resolver.between(ANA, DAN)).isEqualTo(Relationship.FRIEND);
    }

    @Test
    void anybodyElseIsAStranger() {
        assertThat(resolver.between(DAN, ANA)).isEqualTo(Relationship.STRANGER);
    }
}
