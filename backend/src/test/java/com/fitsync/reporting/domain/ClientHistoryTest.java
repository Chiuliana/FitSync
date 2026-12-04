package com.fitsync.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The sums every report shares: averages only over logged days, the weight trend from the 7-day average. */
class ClientHistoryTest {

    private static final LocalDate MONDAY = LocalDate.parse("2026-12-21");
    private static final Period WEEK = new Period(MONDAY, MONDAY.plusDays(6));

    @Test
    void averagesCountOnlyTheDaysWithSomethingLogged() {
        var history = new ClientHistory(WEEK, List.of(), List.of(), List.of(
                day(MONDAY, 3, "2000", 1500, 2000),
                day(MONDAY.plusDays(1), 2, "2501", 0, 2000),
                day(MONDAY.plusDays(2), 0, "0", 0, 2000)));                       // nothing logged

        assertThat(history.daysWithFood()).isEqualTo(2);
        assertThat(history.averageKcal()).isEqualByComparingTo("2251");                // (2000 + 2501) / 2, rounded
        assertThat(history.averageWaterMl()).isEqualTo(1500);
    }

    @Test
    void withNothingLoggedTheAveragesAndTheTrendAreEmpty() {
        var history = new ClientHistory(WEEK, List.of(), List.of(new WeighIn(MONDAY, new BigDecimal("80"),
                new BigDecimal("80"))), List.of());

        assertThat(history.averageKcal()).isNull();
        assertThat(history.averageWaterMl()).isNull();
        assertThat(history.weightChangeKg()).isNull();                                // one weigh-in is no trend
        assertThat(history.weightEndKg()).isEqualByComparingTo("80");
        assertThat(history.summary().days()).isEqualTo(7);
    }

    @Test
    void theTrendUsesTheFirstAndLastWeighInWhateverOrderTheyCameIn() {
        var history = new ClientHistory(WEEK, List.of(), List.of(
                new WeighIn(MONDAY.plusDays(5), new BigDecimal("79.6"), new BigDecimal("79.9")),
                new WeighIn(MONDAY, new BigDecimal("80.0"), new BigDecimal("80.4"))), List.of());

        assertThat(history.weightChangeKg()).isEqualByComparingTo("-0.5");
    }

    @Test
    void aDayIsOnTargetWithinTenPercent() {
        assertThat(day(MONDAY, 1, "2200", 0, 2000).onCalorieTarget()).isTrue();          // exactly +10%
        assertThat(day(MONDAY, 1, "1800", 0, 2000).onCalorieTarget()).isTrue();          // exactly -10%
        assertThat(day(MONDAY, 1, "2201", 0, 2000).onCalorieTarget()).isFalse();
        assertThat(day(MONDAY, 0, "2000", 0, 2000).onCalorieTarget()).isFalse();         // nothing logged
        assertThat(day(MONDAY, 1, "2000", 0, null).onCalorieTarget()).isFalse();         // no target
    }

    private static NutritionDay day(LocalDate date, int meals, String kcal, int waterMl, Integer targetKcal) {
        return new NutritionDay(date, meals, new BigDecimal(kcal), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                waterMl, targetKcal, null);
    }
}
