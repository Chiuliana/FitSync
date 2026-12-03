package com.fitsync.social.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipStatus;
import com.fitsync.social.domain.UserId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Friendships against a real PostgreSQL (FR-19). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaFriendshipRepositoryTest {

    private static final Instant ASKED = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    JpaFriendshipRepository friendships;

    private final UserId ana = new UserId(UUID.randomUUID());
    private final UserId dan = new UserId(UUID.randomUUID());

    @Test
    void savesARequestAndItsAnswer() {
        var request = ask(ana, dan);
        assertThat(friendships.findById(request.id())).hasValueSatisfying(found -> {
            assertThat(found.requesterId()).isEqualTo(ana);
            assertThat(found.addresseeId()).isEqualTo(dan);
            assertThat(found.status()).isEqualTo(FriendshipStatus.PENDING);
            assertThat(found.requestedAt()).isEqualTo(ASKED);
        });

        request.accept(dan, ASKED.plusSeconds(60)).orElseThrow();
        friendships.save(request);

        var found = friendships.findById(request.id()).orElseThrow();
        assertThat(found.isAccepted()).isTrue();
        assertThat(found.respondedAt()).hasValue(ASKED.plusSeconds(60));
        assertThat(friendships.findById(FriendshipId.newId())).isEmpty();
    }

    @Test
    void findsTheLiveFriendshipWhoeverAsked() {
        var request = ask(ana, dan);

        assertThat(friendships.findLiveBetween(ana, dan)).hasValueSatisfying(f -> assertThat(f.id()).isEqualTo(request.id()));
        assertThat(friendships.findLiveBetween(dan, ana)).hasValueSatisfying(f -> assertThat(f.id()).isEqualTo(request.id()));
        assertThat(friendships.findLiveBetween(ana, new UserId(UUID.randomUUID()))).isEmpty();

        request.reject(dan, ASKED.plusSeconds(60)).orElseThrow();
        friendships.save(request);
        assertThat(friendships.findLiveBetween(ana, dan)).isEmpty();          // a "no" lets them try again
    }

    @Test
    void listsEveryFriendshipOfAUserTheLatestFirst() {
        var eve = new UserId(UUID.randomUUID());
        var asked = ask(ana, dan);
        var received = Friendship.request(FriendshipId.newId(), eve, ana, ASKED.plusSeconds(60)).orElseThrow();
        friendships.save(received);
        ask(dan, eve);                                                          // not Ana's

        assertThat(friendships.findByUser(ana)).extracting(Friendship::id).containsExactly(received.id(), asked.id());
    }

    @Test
    void theDatabaseKeepsOneLiveFriendshipPerPairInEitherDirection() {
        ask(ana, dan);

        assertThatThrownBy(() -> ask(dan, ana)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void afterANoTheyMayAskAgain() {
        var first = ask(ana, dan);
        first.reject(dan, ASKED.plusSeconds(60)).orElseThrow();
        friendships.save(first);

        var again = ask(dan, ana);

        assertThat(friendships.findLiveBetween(ana, dan)).hasValueSatisfying(f -> assertThat(f.id()).isEqualTo(again.id()));
        assertThat(friendships.findByUser(ana)).hasSize(2);
    }

    private Friendship ask(UserId from, UserId to) {
        var request = Friendship.request(FriendshipId.newId(), from, to, ASKED).orElseThrow();
        friendships.save(request);
        return request;
    }
}
