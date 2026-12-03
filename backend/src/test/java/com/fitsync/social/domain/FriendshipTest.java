package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-19: one person asks, only the other answers, once. */
class FriendshipTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());
    private static final UserId EVE = new UserId(UUID.randomUUID());
    private static final Instant ASKED = Instant.parse("2026-12-14T10:00:00Z");
    private static final Instant ANSWERED = ASKED.plusSeconds(600);

    private final Friendship request = Friendship.request(FriendshipId.newId(), ANA, DAN, ASKED).orElseThrow();

    @Test
    void aRequestWaitsForTheOtherPerson() {
        assertThat(request.status()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(request.requesterId()).isEqualTo(ANA);
        assertThat(request.addresseeId()).isEqualTo(DAN);
        assertThat(request.requestedAt()).isEqualTo(ASKED);
        assertThat(request.respondedAt()).isEmpty();
        assertThat(request.isAccepted()).isFalse();
        assertThat(request.status().isLive()).isTrue();                  // blocks a second request
    }

    @Test
    void nobodyBefriendsThemselves() {
        assertThat(Friendship.request(FriendshipId.newId(), ANA, ANA, ASKED))
                .isEqualTo(Result.failure(SocialErrors.CANNOT_BEFRIEND_SELF));
    }

    @Test
    void theAddresseeAcceptsOrRejects() {
        assertThat(request.accept(DAN, ANSWERED)).isEqualTo(Result.success(request));
        assertThat(request.isAccepted()).isTrue();
        assertThat(request.respondedAt()).hasValue(ANSWERED);
        assertThat(request.status().isLive()).isTrue();

        var other = Friendship.request(FriendshipId.newId(), ANA, EVE, ASKED).orElseThrow();
        other.reject(EVE, ANSWERED).orElseThrow();
        assertThat(other.status()).isEqualTo(FriendshipStatus.REJECTED);
        assertThat(other.status().isLive()).isFalse();
    }

    @Test
    void onlyTheAddresseeAnswersAndOnlyOnce() {
        assertThat(request.accept(ANA, ANSWERED)).isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND));
        assertThat(request.reject(EVE, ANSWERED)).isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND));
        assertThat(request.status()).isEqualTo(FriendshipStatus.PENDING);

        request.reject(DAN, ANSWERED).orElseThrow();
        assertThat(request.accept(DAN, ANSWERED)).isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_ANSWERED));
        assertThat(request.status()).isEqualTo(FriendshipStatus.REJECTED);
    }

    @Test
    void itIsTheSameFriendshipSeenFromEitherSide() {
        assertThat(request.involves(ANA)).isTrue();
        assertThat(request.involves(DAN)).isTrue();
        assertThat(request.involves(EVE)).isFalse();
        assertThat(request.otherThan(ANA)).isEqualTo(DAN);
        assertThat(request.otherThan(DAN)).isEqualTo(ANA);
        assertThatIllegalArgumentException().isThrownBy(() -> request.otherThan(EVE));
    }

    @Test
    void aStoredFriendshipMustMakeSense() {
        var id = FriendshipId.newId();
        assertThat(Friendship.reconstitute(id, ANA, DAN, FriendshipStatus.ACCEPTED, ASKED, ANSWERED).isAccepted())
                .isTrue();
        assertThatIllegalArgumentException().isThrownBy(() ->
                Friendship.reconstitute(id, ANA, ANA, FriendshipStatus.PENDING, ASKED, null));
        assertThatIllegalArgumentException().isThrownBy(() ->
                Friendship.reconstitute(id, ANA, DAN, FriendshipStatus.PENDING, ASKED, ANSWERED));
        assertThatIllegalArgumentException().isThrownBy(() ->
                Friendship.reconstitute(id, ANA, DAN, FriendshipStatus.ACCEPTED, ASKED, null));
    }

    @Test
    void idsAreValues() {
        var uuid = UUID.randomUUID();
        assertThat(new UserId(uuid)).isEqualTo(new UserId(uuid)).hasToString(uuid.toString());
        assertThat(new FriendshipId(uuid)).hasToString(uuid.toString());
        assertThat(FriendshipId.newId()).isNotEqualTo(FriendshipId.newId());
    }
}
