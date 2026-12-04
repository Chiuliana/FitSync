package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * <b>Proxy pattern</b> (FR-20, NFR-02): the {@link PrivacyProgressProxy} lets a part of the progress through only when
 * the owner's settings allow it for this viewer, and when it does not, the real reader is never called.
 */
class PrivacyProgressProxyTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());          // the owner of the progress
    private static final UserId DAN = new UserId(UUID.randomUUID());          // Ana's friend
    private static final UserId MARIA = new UserId(UUID.randomUUID());        // Ana's coach
    private static final UserId EVE = new UserId(UUID.randomUUID());          // a stranger
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final CountingReader real = new CountingReader();
    private final SocialFakes.Settings settings = new SocialFakes.Settings();
    private final SocialFakes.Friendships friendships = new SocialFakes.Friendships();
    private final SocialFakes.Coaches coaches = new SocialFakes.Coaches();
    private final RelationshipResolver relationships = new RelationshipResolver(friendships, coaches, NoBlocks.INSTANCE);

    PrivacyProgressProxyTest() {
        var friendship = Friendship.request(FriendshipId.newId(), ANA, DAN, NOW).orElseThrow();
        friendship.accept(DAN, NOW).orElseThrow();
        friendships.save(friendship);
        coaches.link(MARIA, ANA);
    }

    @Test
    void theProxyIsAProgressReaderLikeTheRealOne() {
        ProgressReader reader = proxyFor(ANA);

        assertThat(reader).isInstanceOf(ProgressReader.class);
        assertThat(reader.latestWeight(ANA)).isEqualTo(real.latestWeight(ANA));    // same answer, same type
    }

    @Test
    void byDefaultOnlyTheOwnerSeesAnything() {
        assertThat(proxyFor(ANA).latestWeight(ANA)).isInstanceOf(ProgressPart.Visible.class);
        assertThat(proxyFor(ANA).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Visible.class);
        for (UserId other : List.of(DAN, MARIA, EVE)) {
            assertThat(proxyFor(other).latestWeight(ANA)).isInstanceOf(ProgressPart.Hidden.class);
            assertThat(proxyFor(other).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Hidden.class);
        }
        assertThat(real.calls).isEqualTo(2);                                    // only Ana's own two reads
    }

    @Test
    void aHiddenPartIsNeverReadFromTheRealReader() {
        share(DataType.WEIGHT, Visibility.FRIENDS);

        var forEve = proxyFor(EVE);
        assertThat(forEve.latestWeight(ANA)).isEqualTo(ProgressPart.hidden());
        assertThat(forEve.recentWorkouts(ANA)).isEqualTo(ProgressPart.hidden());

        assertThat(real.calls).isZero();
    }

    @Test
    void eachKindOfDataIsCheckedOnItsOwn() {
        share(DataType.WEIGHT, Visibility.FRIENDS);                             // workouts stay private

        var forDan = proxyFor(DAN);
        assertThat(forDan.latestWeight(ANA)).isEqualTo(real.latestWeight(ANA));
        assertThat(forDan.recentWorkouts(ANA)).isInstanceOf(ProgressPart.Hidden.class);
    }

    @Test
    void theCoachLevelIsForTheCoachNotForFriends() {
        share(DataType.WORKOUTS, Visibility.COACH);

        assertThat(proxyFor(MARIA).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Visible.class);
        assertThat(proxyFor(DAN).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Hidden.class);
        assertThat(proxyFor(EVE).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Hidden.class);
    }

    @Test
    void theFriendsLevelIncludesTheCoach() {
        share(DataType.WORKOUTS, Visibility.FRIENDS);

        assertThat(proxyFor(DAN).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Visible.class);
        assertThat(proxyFor(MARIA).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Visible.class);
        assertThat(proxyFor(EVE).recentWorkouts(ANA)).isInstanceOf(ProgressPart.Hidden.class);
    }

    @Test
    void publicMeansEverySignedInUser() {
        share(DataType.WEIGHT, Visibility.PUBLIC);

        assertThat(proxyFor(EVE).latestWeight(ANA)).isInstanceOf(ProgressPart.Visible.class);
    }

    @Test
    void aWaitingFriendRequestIsNotAFriendship() {
        var carl = new UserId(UUID.randomUUID());
        friendships.save(Friendship.request(FriendshipId.newId(), carl, ANA, NOW).orElseThrow());
        share(DataType.WEIGHT, Visibility.FRIENDS);

        assertThat(proxyFor(carl).latestWeight(ANA)).isInstanceOf(ProgressPart.Hidden.class);
    }

    @Test
    void aChangedSettingCountsAtOnce() {
        var forDan = proxyFor(DAN);
        assertThat(forDan.latestWeight(ANA)).isInstanceOf(ProgressPart.Hidden.class);

        share(DataType.WEIGHT, Visibility.FRIENDS);

        assertThat(forDan.latestWeight(ANA)).isInstanceOf(ProgressPart.Visible.class);    // no stale copy
    }

    private ProgressReader proxyFor(UserId viewer) {
        return new PrivacyProgressProxy(real, viewer, settings, relationships);
    }

    private void share(DataType type, Visibility level) {
        var mine = settings.findByUser(ANA);
        mine.change(type, level);
        settings.save(mine);
    }

    /** The real subject's stand-in: always answers with data, and counts how often it is asked. */
    private static final class CountingReader implements ProgressReader {
        private static final WeightProgress WEIGHT =
                new WeightProgress(LocalDate.of(2026, 12, 15), new BigDecimal("64.2"), new BigDecimal("64.5"));
        private static final WorkoutProgress WORKOUT =
                new WorkoutProgress(UUID.randomUUID(), NOW, 3, 9, new BigDecimal("4200.00"), 0);
        int calls;

        @Override
        public ProgressPart<Optional<WeightProgress>> latestWeight(UserId owner) {
            calls++;
            return ProgressPart.visible(Optional.of(WEIGHT));
        }

        @Override
        public ProgressPart<List<WorkoutProgress>> recentWorkouts(UserId owner) {
            calls++;
            return ProgressPart.visible(List.of(WORKOUT));
        }
    }
}
