package com.fitsync.metrics.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The 7-day moving average of body weight (FR-15).
 * <p>
 * Body weight goes up and down by a kilogram or more from one day to the next (water, salt, the last meal), which
 * hides the real trend. The average of a day is the mean of the weigh-ins on that day and the six days before it:
 * the daily noise cancels out and the trend shows. Days without a weigh-in are skipped, not counted as zero; a day
 * with no weigh-in in its whole window has no average.
 * <p>
 * Plain Java, no framework: the rule is tested on its own with exact numbers.
 */
public final class MovingAverage {

    /** The window: the day itself and the six days before it. */
    public static final int DAYS = 7;

    private final TreeMap<LocalDate, BigDecimal> kgByDay = new TreeMap<>();

    /** @param weighIns the client's weigh-ins; at most one per day, see {@link BodyWeight} */
    public MovingAverage(Collection<BodyWeight> weighIns) {
        for (var weighIn : weighIns) {
            if (kgByDay.put(weighIn.date().value(), weighIn.weight().value()) != null) {
                throw new IllegalArgumentException("Two weigh-ins on " + weighIn.date());
            }
        }
    }

    /** The mean of the weigh-ins from {@code day - 6} to {@code day}, rounded half up to 0.01 kg. */
    public Optional<BigDecimal> on(LocalDate day) {
        Map<LocalDate, BigDecimal> window = kgByDay.subMap(day.minusDays(DAYS - 1L), true, day, true);
        if (window.isEmpty()) {
            return Optional.empty();
        }
        var sum = window.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(sum.divide(BigDecimal.valueOf(window.size()), 2, RoundingMode.HALF_UP));
    }
}
