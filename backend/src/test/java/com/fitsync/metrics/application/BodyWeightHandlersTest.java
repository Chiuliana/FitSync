package com.fitsync.metrics.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.metrics.domain.BodyWeight;
import com.fitsync.metrics.domain.BodyWeightLogged;
import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.MetricsErrors;
import com.fitsync.metrics.domain.WeighInDate;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-14, FR-15: logging and correcting a weight, the chart, and the latest weight for other modules. */
class BodyWeightHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T06:45:00Z"), ZoneOffset.UTC);

    private final InMemoryWeights weights = new InMemoryWeights();
    private final List<DomainEvent> dispatched = new ArrayList<>();
    private final DomainEventDispatcher events = dispatched::add;
    private final LogBodyWeightHandler log = new LogBodyWeightHandler(weights, events, CLOCK);
    private final GetBodyWeightHistoryHandler history = new GetBodyWeightHistoryHandler(weights, CLOCK);
    private final GetLatestBodyWeightHandler latest = new GetLatestBodyWeightHandler(weights);

    @Test
    void logsAWeightAnswersWithTheAverageAndPublishesTheEvent() {
        log(1, "76.0");
        var answer = log(2, "75.4").orElseThrow();

        assertThat(answer.kg()).isEqualByComparingTo("75.40");
        assertThat(answer.average7dKg()).isEqualByComparingTo("75.70");     // (76.0 + 75.4) / 2
        assertThat(answer.loggedAt()).isEqualTo(CLOCK.instant());
        assertThat(dispatched).hasSize(2).last().isInstanceOfSatisfying(BodyWeightLogged.class, event -> {
            assertThat(event.clientId()).isEqualTo(new ClientId(ANA));
            assertThat(event.weight().value()).isEqualByComparingTo("75.4");
        });
    }

    @Test
    void theSameDayAgainCorrectsTheWeighInAndKeepsItsId() {
        var first = log(3, "76.4").orElseThrow();

        var corrected = log(3, "75.4").orElseThrow();

        assertThat(corrected.id()).isEqualTo(first.id());
        assertThat(corrected.kg()).isEqualByComparingTo("75.4");
        assertThat(weights.stored).hasSize(1);
        assertThat(dispatched).hasSize(2);                                    // a correction is news too
    }

    @Test
    void refusesInvalidWeighInsPublishesNothingAndSavesNothing() {
        assertThat(log.handle(new LogBodyWeightCommand(ANA, TODAY, new BigDecimal("7.5"))))
                .isEqualTo(Result.failure(MetricsErrors.WEIGHT_INVALID));
        assertThat(log.handle(new LogBodyWeightCommand(ANA, TODAY.plusDays(2), new BigDecimal("75"))))
                .isEqualTo(Result.failure(MetricsErrors.DATE_INVALID));
        assertThat(log.handle(new LogBodyWeightCommand(ANA, null, new BigDecimal("75"))))
                .isEqualTo(Result.failure(MetricsErrors.DATE_INVALID));

        assertThat(weights.stored).isEmpty();
        assertThat(dispatched).isEmpty();
    }

    @Test
    void theChartHasOnePointPerDayWithTheWeighInAndTheAverage() {
        // the week of MovingAverageTest, through the use case
        List.of(new String[] {"1", "76.0"}, new String[] {"2", "75.4"}, new String[] {"3", "76.2"},
                new String[] {"5", "75.0"}, new String[] {"6", "75.8"}, new String[] {"7", "75.2"},
                new String[] {"8", "74.6"}).forEach(entry -> log(Integer.parseInt(entry[0]), entry[1]));

        var chart = history.handle(new GetBodyWeightHistoryQuery(ANA, day(4), day(8))).orElseThrow();

        assertThat(chart.days()).extracting(BodyWeightHistoryView.DayView::date)
                .containsExactly(day(4), day(5), day(6), day(7), day(8));
        assertThat(chart.days().getFirst().kg()).isNull();                       // no weigh-in on 4 Dec ...
        assertThat(chart.days().getFirst().average7dKg()).isEqualByComparingTo("75.87");   // ... but an average
        assertThat(chart.days().get(3).kg()).isEqualByComparingTo("75.2");
        assertThat(chart.days().get(3).average7dKg()).isEqualByComparingTo("75.60");
        assertThat(chart.days().get(4).average7dKg()).isEqualByComparingTo("75.37");
    }

    @Test
    void theChartShowsTheLast30DaysByDefaultAndRefusesImpossiblePeriods() {
        var chart = history.handle(new GetBodyWeightHistoryQuery(ANA, null, null)).orElseThrow();

        assertThat(chart.to()).isEqualTo(TODAY);
        assertThat(chart.from()).isEqualTo(TODAY.minusDays(29));
        assertThat(chart.days()).hasSize(30).allSatisfy(point -> assertThat(point.kg()).isNull());
        assertThat(history.handle(new GetBodyWeightHistoryQuery(ANA, TODAY, TODAY.minusDays(1))))
                .isEqualTo(Result.failure(MetricsErrors.RANGE_INVALID));
        assertThat(history.handle(new GetBodyWeightHistoryQuery(ANA, TODAY.minusDays(366), TODAY)))
                .isEqualTo(Result.failure(MetricsErrors.RANGE_INVALID));          // 367 days
        assertThat(history.handle(new GetBodyWeightHistoryQuery(ANA, TODAY.minusDays(365), TODAY)).isSuccess())
                .isTrue();
    }

    @Test
    void theLatestWeighInComesWithItsAverage() {
        assertThat(latest.handle(ANA)).isEmpty();

        log(5, "75.0");
        log(7, "75.2");
        log(6, "75.8");                                                       // logged late: still not the latest

        assertThat(latest.handle(ANA)).hasValueSatisfying(view -> {
            assertThat(view.date()).isEqualTo(day(7));
            assertThat(view.kg()).isEqualByComparingTo("75.2");
            assertThat(view.average7dKg()).isEqualByComparingTo("75.33");    // 226.0 / 3 = 75.333...
        });
        assertThat(latest.handle(UUID.randomUUID())).isEmpty();
    }

    private Result<BodyWeightView> log(int dayOfDecember, String kg) {
        return log.handle(new LogBodyWeightCommand(ANA, day(dayOfDecember), new BigDecimal(kg)));
    }

    private static LocalDate day(int dayOfDecember) {
        return LocalDate.of(2026, 12, dayOfDecember);
    }

    private static final class InMemoryWeights implements BodyWeightRepository {
        final Map<Object, BodyWeight> stored = new LinkedHashMap<>();

        @Override
        public Optional<BodyWeight> findByOwnerAndDate(ClientId owner, WeighInDate date) {
            return stored.values().stream()
                    .filter(w -> w.ownerId().equals(owner) && w.date().equals(date)).findFirst();
        }

        @Override
        public List<BodyWeight> findByOwnerBetween(ClientId owner, WeighInDate from, WeighInDate to) {
            return stored.values().stream()
                    .filter(w -> w.ownerId().equals(owner) && w.date().compareTo(from) >= 0 && w.date().compareTo(to) <= 0)
                    .sorted(Comparator.comparing(BodyWeight::date)).toList();
        }

        @Override
        public Optional<BodyWeight> findLatest(ClientId owner) {
            return stored.values().stream().filter(w -> w.ownerId().equals(owner))
                    .max(Comparator.comparing(BodyWeight::date));
        }

        @Override
        public void save(BodyWeight weighIn) {
            stored.put(weighIn.id(), weighIn);
        }
    }
}
