package com.fitsync.coaching.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.BodyWeightReading;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.ClientSuggestion;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.CompletedWorkout;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-18: the coach's view of a client's progress, put together from workouts, body weight and suggestions. */
class GetClientProgressHandlerTest {

    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    // Wednesday 9 December 2026, 12:00 UTC: this week started on Monday 7 December
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC);
    private static final Instant ACCEPTED = Instant.parse("2026-10-01T10:00:00Z");

    private final List<CoachClient> links = new ArrayList<>();
    private final List<CompletedWorkout> workouts = new ArrayList<>();
    private final List<Instant> askedSince = new ArrayList<>();
    private Optional<BodyWeightReading> weight = Optional.empty();
    private int proposed;

    private final GetClientProgressHandler handler = new GetClientProgressHandler(new Links(),
            (client, since) -> {
                askedSince.add(since);
                return workouts.stream().filter(w -> !w.completedAt().isBefore(since)).toList();
            },
            client -> weight, new Suggestions(), new Users(), CLOCK);

    @Test
    void showsTwelveWeeksOfVolumeTheOldestFirstWithEmptyWeeksAsZero() {
        anaIsMariasClient();
        workout("2026-12-07T00:00:00Z", "1000");        // Monday 00:00: this week
        workout("2026-12-06T23:59:00Z", "500");         // Sunday 23:59: last week
        workout("2026-12-05T10:00:00Z", "700");         // Saturday: last week
        workout("2026-09-21T10:00:00Z", "300");         // the Monday 11 weeks ago: the oldest week shown

        var progress = handler.handle(MARIA, ANA).orElseThrow();

        var weeks = progress.weeklyVolume();
        assertThat(weeks).hasSize(12);
        assertThat(weeks.getFirst().weekStart()).isEqualTo(LocalDate.of(2026, 9, 21));
        assertThat(weeks.getFirst().volumeKg()).isEqualByComparingTo("300");
        assertThat(weeks.getLast().weekStart()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(weeks.getLast().workouts()).isEqualTo(1);
        assertThat(weeks.getLast().volumeKg()).isEqualByComparingTo("1000");
        assertThat(weeks.get(10).workouts()).isEqualTo(2);
        assertThat(weeks.get(10).volumeKg()).isEqualByComparingTo("1200");
        assertThat(weeks.get(5).workouts()).isZero();
        assertThat(weeks.get(5).volumeKg()).isEqualByComparingTo("0");
        assertThat(askedSince).containsExactly(Instant.parse("2026-09-21T00:00:00Z"));
    }

    @Test
    void countsTheLastSevenDaysAndListsTheTenLatestWorkouts() {
        anaIsMariasClient();
        for (int day = 0; day < 12; day++) {           // one a day, the latest first, like Training returns them
            workout(CLOCK.instant().minusSeconds(86_400L * day + 3600).toString(), "100");
        }

        var progress = handler.handle(MARIA, ANA).orElseThrow();

        assertThat(progress.workoutsLast7Days()).isEqualTo(7);
        assertThat(progress.recentWorkouts()).hasSize(10);
        assertThat(progress.recentWorkouts().getFirst().completedAt()).isEqualTo(CLOCK.instant().minusSeconds(3600));
    }

    @Test
    void showsTheClientTheWeightAndTheSuggestionsToReview() {
        anaIsMariasClient();
        weight = Optional.of(new BodyWeightReading(LocalDate.of(2026, 12, 9), new BigDecimal("64.2"),
                new BigDecimal("64.6")));
        proposed = 2;

        var progress = handler.handle(MARIA, ANA).orElseThrow();

        assertThat(progress.clientEmail()).isEqualTo("ana@example.com");
        assertThat(progress.coachedSince()).isEqualTo(ACCEPTED);
        assertThat(progress.bodyWeight()).isEqualTo(new ClientProgressView.BodyWeight(LocalDate.of(2026, 12, 9),
                new BigDecimal("64.2"), new BigDecimal("64.6")));
        assertThat(progress.suggestionsToReview()).isEqualTo(2);
        assertThat(progress.recentWorkouts()).isEmpty();
    }

    @Test
    void aClientWhoNeverWeighedInHasNoWeight() {
        anaIsMariasClient();

        assertThat(handler.handle(MARIA, ANA).orElseThrow().bodyWeight()).isNull();
    }

    @Test
    void onlyTheClientsActiveCoachSeesTheirProgress() {
        var pending = CoachClient.invite(CoachClientId.newId(), new CoachId(MARIA), new ClientId(ANA), ACCEPTED);
        links.add(pending);

        assertThat(handler.handle(MARIA, ANA)).isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_COACHED));
        pending.accept(ACCEPTED);
        assertThat(handler.handle(UUID.randomUUID(), ANA))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_COACHED));
        assertThat(askedSince).isEmpty();                                   // nothing was read
    }

    private void anaIsMariasClient() {
        var link = CoachClient.invite(CoachClientId.newId(), new CoachId(MARIA), new ClientId(ANA),
                ACCEPTED.minusSeconds(60));
        link.accept(ACCEPTED);
        links.add(link);
    }

    private void workout(String completedAt, String volumeKg) {
        workouts.add(new CompletedWorkout(UUID.randomUUID(), Instant.parse(completedAt), 2, 4,
                new BigDecimal(volumeKg)));
    }

    private final class Suggestions implements SuggestionReviews {
        @Override
        public List<ClientSuggestion> proposedFor(Collection<ClientId> clients) {
            var list = new ArrayList<ClientSuggestion>();
            for (int i = 0; i < proposed; i++) {
                list.add(new ClientSuggestion(UUID.randomUUID(), new ClientId(ANA), UUID.randomUUID(), "Squat",
                        BigDecimal.TEN, 5, "HOLD", "PROPOSED", BigDecimal.TEN, 5, ACCEPTED, null));
            }
            return list;
        }

        @Override
        public Result<ClientSuggestion> review(ClientId client, UUID suggestionId, String decision,
                                               BigDecimal weightKg, Integer targetReps) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class Users implements UserDirectory {
        @Override
        public Optional<ClientId> findClientByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Map<UUID, String> emailsOf(Set<UUID> ids) {
            return Map.of(ANA, "ana@example.com");
        }
    }

    private final class Links implements CoachClientRepository {
        @Override
        public void save(CoachClient link) {
            links.add(link);
        }

        @Override
        public Optional<CoachClient> findById(CoachClientId id) {
            return links.stream().filter(link -> link.id().equals(id)).findFirst();
        }

        @Override
        public List<CoachClient> findByCoach(CoachId coach) {
            return links.stream().filter(link -> link.coachId().equals(coach)).toList();
        }

        @Override
        public List<CoachClient> findByClient(ClientId client) {
            return links.stream().filter(link -> link.clientId().equals(client)).toList();
        }

        @Override
        public Optional<CoachClient> findLive(CoachId coach, ClientId client) {
            return Optional.empty();
        }

        @Override
        public Optional<CoachClient> findActiveByClient(ClientId client) {
            return links.stream().filter(link -> link.clientId().equals(client) && link.isActive()).findFirst();
        }
    }
}
