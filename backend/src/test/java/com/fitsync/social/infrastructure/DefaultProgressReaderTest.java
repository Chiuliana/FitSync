package com.fitsync.social.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.metrics.contracts.LatestBodyWeight;
import com.fitsync.social.domain.ProgressPart;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.WeightProgress;
import com.fitsync.social.domain.WorkoutProgress;
import com.fitsync.training.contracts.WorkoutSummary;
import com.fitsync.training.contracts.PersonalRecords;
import com.fitsync.training.contracts.Workouts;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The Proxy's real subject: reads progress through Body Metrics' and Training's contracts, with no privacy check. */
class DefaultProgressReaderTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID WORKOUT = UUID.randomUUID();

    private Instant askedSince;
    private final BodyWeights bodyWeights = client -> client.equals(ANA)
            ? Optional.of(new LatestBodyWeight(ANA, LocalDate.of(2026, 12, 14), new BigDecimal("64.2"),
                    new BigDecimal("64.6")))
            : Optional.empty();
    private final Workouts workouts = (client, since) -> {
        askedSince = since;
        return client.equals(ANA)
                ? List.of(new WorkoutSummary(WORKOUT, Instant.parse("2026-12-14T17:00:00Z"),
                        Instant.parse("2026-12-14T18:00:00Z"), 3, 9, new BigDecimal("4200.00")))
                : List.of();
    };
    private final PersonalRecords records = (client, since) -> client.equals(ANA) ? Map.of(WORKOUT, 2) : Map.of();
    private final DefaultProgressReader reader = new DefaultProgressReader(bodyWeights, workouts, records, CLOCK);

    @Test
    void readsTheLatestWeight() {
        assertThat(reader.latestWeight(new UserId(ANA))).isEqualTo(ProgressPart.visible(Optional.of(
                new WeightProgress(LocalDate.of(2026, 12, 14), new BigDecimal("64.2"), new BigDecimal("64.6")))));
        assertThat(reader.latestWeight(new UserId(UUID.randomUUID())))
                .isEqualTo(ProgressPart.visible(Optional.empty()));
    }

    @Test
    void readsTheWorkoutsOfTheLast30Days() {
        assertThat(reader.recentWorkouts(new UserId(ANA))).isEqualTo(ProgressPart.visible(List.of(
                new WorkoutProgress(WORKOUT, Instant.parse("2026-12-14T18:00:00Z"), 3, 9, new BigDecimal("4200.00"), 2))));
        assertThat(askedSince).isEqualTo(Instant.parse("2026-11-15T10:00:00Z"));
    }
}
