package com.fitsync.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-14: a weigh-in per client and day, its rules, and the event it records. */
class BodyWeightTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final WeighInDate DAY = new WeighInDate(LocalDate.of(2026, 12, 3));
    private static final Instant MORNING = Instant.parse("2026-12-03T06:45:00Z");

    @Test
    void loggingAWeightRecordsBodyWeightLogged() {
        var weighIn = BodyWeight.log(BodyWeightId.newId(), ANA, DAY, Kilograms.of("75.4"), MORNING);

        assertThat(weighIn.weight()).isEqualTo(Kilograms.of("75.40"));
        assertThat(weighIn.pullDomainEvents()).containsExactly(
                new BodyWeightLogged(weighIn.id(), ANA, DAY, Kilograms.of("75.4"), MORNING));
        assertThat(weighIn.pullDomainEvents()).isEmpty();                    // handed out once
    }

    @Test
    void weighingAgainTheSameDayCorrectsTheValueAndRecordsTheEventAgain() {
        var weighIn = BodyWeight.reconstitute(BodyWeightId.newId(), ANA, DAY, Kilograms.of("76.4"), MORNING);
        var later = MORNING.plusSeconds(120);

        weighIn.correct(Kilograms.of("75.4"), later);                        // "I typed 76.4, I meant 75.4"

        assertThat(weighIn.weight()).isEqualTo(Kilograms.of("75.4"));
        assertThat(weighIn.loggedAt()).isEqualTo(later);
        assertThat(weighIn.pullDomainEvents()).singleElement()
                .isEqualTo(new BodyWeightLogged(weighIn.id(), ANA, DAY, Kilograms.of("75.4"), later));
    }

    @Test
    void aStoredWeighInRecordsNoEvent() {
        assertThat(BodyWeight.reconstitute(BodyWeightId.newId(), ANA, DAY, Kilograms.of("75"), MORNING)
                .pullDomainEvents()).isEmpty();
    }

    @Test
    void aWeightIsTwentyToFourHundredKgWithAtMostTwoDecimals() {
        assertThat(Kilograms.of("20")).isLessThan(Kilograms.of("400"));
        assertThat(Kilograms.of("75.4")).hasToString("75.40 kg");
        assertThat(Kilograms.parse(new BigDecimal("75.45"))).isEqualTo(Result.success(Kilograms.of("75.45")));
        assertThat(Kilograms.parse(new BigDecimal("7.5"))).isEqualTo(Result.failure(MetricsErrors.WEIGHT_INVALID));
        assertThat(Kilograms.parse(new BigDecimal("400.01"))).isEqualTo(Result.failure(MetricsErrors.WEIGHT_INVALID));
        assertThat(Kilograms.parse(new BigDecimal("75.455"))).isEqualTo(Result.failure(MetricsErrors.WEIGHT_INVALID));
        assertThat(Kilograms.parse(null)).isEqualTo(Result.failure(MetricsErrors.WEIGHT_INVALID));
        assertThatIllegalArgumentException().isThrownBy(() -> Kilograms.of("19.99"));
    }

    @Test
    void theDayIsTheClientsAndMayBeOneDayAheadOfTheServer() {
        var serverToday = LocalDate.of(2026, 12, 3);

        assertThat(WeighInDate.parse(serverToday.plusDays(1), serverToday).isSuccess()).isTrue();
        assertThat(WeighInDate.parse(serverToday.minusDays(WeighInDate.MAX_DAYS_BACK), serverToday).isSuccess())
                .isTrue();
        assertThat(WeighInDate.parse(serverToday.plusDays(2), serverToday))
                .isEqualTo(Result.failure(MetricsErrors.DATE_INVALID));
        assertThat(WeighInDate.parse(serverToday.minusDays(WeighInDate.MAX_DAYS_BACK + 1), serverToday))
                .isEqualTo(Result.failure(MetricsErrors.DATE_INVALID));
        assertThat(WeighInDate.parse(null, serverToday)).isEqualTo(Result.failure(MetricsErrors.DATE_INVALID));
        assertThat(new WeighInDate(serverToday)).hasToString("2026-12-03").isLessThan(new WeighInDate(serverToday.plusDays(1)));
    }
}
