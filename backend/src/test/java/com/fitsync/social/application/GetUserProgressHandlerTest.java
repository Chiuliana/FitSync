package com.fitsync.social.application;

import com.fitsync.social.domain.NoBlocks;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.social.domain.CoachDirectory;
import com.fitsync.social.domain.DataType;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.PrivacySettings;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.ProgressPart;
import com.fitsync.social.domain.ProgressReader;
import com.fitsync.social.domain.ProgressReaders;
import com.fitsync.social.domain.RelationshipResolver;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.Visibility;
import com.fitsync.social.domain.WeightProgress;
import com.fitsync.social.domain.WorkoutProgress;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-20: the handler always reads through the privacy Proxy and shows hidden parts as hidden. */
class GetUserProgressHandlerTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID EVE = UUID.randomUUID();
    private static final Instant DONE = Instant.parse("2026-12-15T10:00:00Z");
    private static final UUID WORKOUT_ID = UUID.randomUUID();

    private final Map<UserId, PrivacySettings> stored = new HashMap<>();
    private final PrivacySettingsRepository settings = new PrivacySettingsRepository() {
        @Override
        public PrivacySettings findByUser(UserId user) {
            return stored.getOrDefault(user, PrivacySettings.defaultsFor(user));
        }

        @Override
        public void save(PrivacySettings saved) {
            stored.put(saved.userId(), saved);
        }
    };
    private final FriendshipRepository noFriends = new FriendshipRepository() {
        @Override
        public void save(Friendship friendship) {
        }

        @Override
        public void delete(FriendshipId id) {
        }

        @Override
        public Optional<Friendship> findById(FriendshipId id) {
            return Optional.empty();
        }

        @Override
        public Optional<Friendship> findLiveBetween(UserId one, UserId other) {
            return Optional.empty();
        }

        @Override
        public List<Friendship> findByUser(UserId user) {
            return List.of();
        }
    };
    private final CoachDirectory noCoaches = (coach, client) -> false;
    private Optional<WeightProgress> weight = Optional.of(
            new WeightProgress(LocalDate.of(2026, 12, 15), new BigDecimal("64.2"), new BigDecimal("64.5")));
    private final ProgressReader real = new ProgressReader() {
        @Override
        public ProgressPart<Optional<WeightProgress>> latestWeight(UserId owner) {
            return ProgressPart.visible(weight);
        }

        @Override
        public ProgressPart<List<WorkoutProgress>> recentWorkouts(UserId owner) {
            return ProgressPart.visible(List.of(new WorkoutProgress(WORKOUT_ID, DONE, 2, 6, new BigDecimal("800"), 0)));
        }
    };
    private final GetUserProgressHandler handler =
            new GetUserProgressHandler(new ProgressReaders(real, settings,
                    new RelationshipResolver(noFriends, noCoaches, NoBlocks.INSTANCE)));

    @Test
    void theOwnerSeesEveryPart() {
        var view = handler.handle(ANA, ANA);

        assertThat(view.userId()).isEqualTo(ANA);
        assertThat(view.weight()).isEqualTo(new UserProgressView.WeightPart(true,
                new UserProgressView.Weight(LocalDate.of(2026, 12, 15), new BigDecimal("64.2"), new BigDecimal("64.5"))));
        assertThat(view.workouts()).isEqualTo(new UserProgressView.WorkoutsPart(true,
                List.of(new UserProgressView.Workout(WORKOUT_ID, DONE, 2, 6, new BigDecimal("800")))));
    }

    @Test
    void aStrangerGetsHiddenPartsWithNoData() {
        var view = handler.handle(EVE, ANA);

        assertThat(view.weight()).isEqualTo(new UserProgressView.WeightPart(false, null));
        assertThat(view.workouts()).isEqualTo(new UserProgressView.WorkoutsPart(false, List.of()));
    }

    @Test
    void aSharedPartWithNoDataIsVisibleButEmpty() {
        var mine = PrivacySettings.defaultsFor(new UserId(ANA));
        mine.change(DataType.WEIGHT, Visibility.PUBLIC);
        settings.save(mine);
        weight = Optional.empty();                                              // Ana never weighed in

        assertThat(handler.handle(EVE, ANA).weight()).isEqualTo(new UserProgressView.WeightPart(true, null));
    }
}
