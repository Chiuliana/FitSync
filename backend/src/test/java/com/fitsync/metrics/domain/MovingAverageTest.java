package com.fitsync.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * FR-15: the 7-day moving average. A real week where the scale jumps by more than a kilogram from day to day while
 * the trend goes down slowly; every expected value is worked out by hand in the comments.
 */
class MovingAverageTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());

    //                          1 Dec   2 Dec   3 Dec   (4 Dec skipped)   5 Dec   6 Dec   7 Dec   8 Dec
    private final MovingAverage week = new MovingAverage(List.of(
            weighIn(1, "76.0"), weighIn(2, "75.4"), weighIn(3, "76.2"),
            weighIn(5, "75.0"), weighIn(6, "75.8"), weighIn(7, "75.2"), weighIn(8, "74.6")));

    @Test
    void theAverageOfADayIsTheMeanOfThatDayAndTheSixBefore() {
        // 1-7 Dec: (76.0 + 75.4 + 76.2 + 75.0 + 75.8 + 75.2) / 6 = 453.6 / 6 = 75.60
        assertThat(week.on(day(7))).hasValueSatisfying(kg -> assertThat(kg).isEqualByComparingTo("75.60"));
        // 2-8 Dec: (75.4 + 76.2 + 75.0 + 75.8 + 75.2 + 74.6) / 6 = 452.2 / 6 = 75.3666... → 75.37
        assertThat(week.on(day(8))).hasValueSatisfying(kg -> assertThat(kg).isEqualByComparingTo("75.37"));
    }

    @Test
    void theNoiseDisappearsButTheTrendStays() {
        // The scale jumped 1.2 kg from 3 to 5 Dec; the average moved by a few hundred grams and only downwards.
        var day7 = week.on(day(7)).orElseThrow();
        var day8 = week.on(day(8)).orElseThrow();
        assertThat(day8).isLessThan(day7);
    }

    @Test
    void daysWithoutAWeighInAreSkippedNotCountedAsZero() {
        // 4 Dec has no weigh-in, but its window does: (76.0 + 75.4 + 76.2) / 3 = 75.866... → 75.87
        assertThat(week.on(day(4))).hasValueSatisfying(kg -> assertThat(kg).isEqualByComparingTo("75.87"));
        // the first day: the average of one weigh-in is that weigh-in
        assertThat(week.on(day(1))).hasValueSatisfying(kg -> assertThat(kg).isEqualByComparingTo("76.00"));
    }

    @Test
    void aWeekWithoutAnyWeighInHasNoAverage() {
        // 14 Dec still sees 8 Dec (its window is 8-14 Dec); 15 Dec sees nothing
        assertThat(week.on(day(14))).hasValueSatisfying(kg -> assertThat(kg).isEqualByComparingTo("74.60"));
        assertThat(week.on(day(15))).isEmpty();
        assertThat(week.on(LocalDate.of(2026, 11, 30))).isEmpty();
        assertThat(new MovingAverage(List.of()).on(day(1))).isEmpty();
    }

    @Test
    void refusesTwoWeighInsOnTheSameDay() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new MovingAverage(List.of(weighIn(1, "76"), weighIn(1, "75"))));
    }

    private static BodyWeight weighIn(int dayOfDecember, String kg) {
        return BodyWeight.reconstitute(BodyWeightId.newId(), ANA, new WeighInDate(day(dayOfDecember)),
                Kilograms.of(kg), Instant.parse("2026-12-01T06:00:00Z"));
    }

    private static LocalDate day(int dayOfDecember) {
        return LocalDate.of(2026, 12, dayOfDecember);
    }
}
