package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * The whole period at a glance.
 *
 * @param daysWithFood        days on which the client logged food
 * @param daysOnCalorieTarget of those, the days within 10% of the calorie target
 * @param averageKcal         over the days with food; {@code null} when there were none
 * @param averageWaterMl      over the days with water; {@code null} when there were none
 * @param weightChangeKg      the 7-day average at the last weigh-in minus at the first; {@code null} with fewer than
 *                            two weigh-ins
 */
public record ReportSummary(int days, int workouts, int trainingDays, int workingSets, BigDecimal volumeKg,
                            int daysWithFood, int daysOnCalorieTarget, BigDecimal averageKcal,
                            Integer averageWaterMl, BigDecimal weightStartKg, BigDecimal weightEndKg,
                            BigDecimal weightChangeKg) {

    public ReportSummary {
        Objects.requireNonNull(volumeKg, "volumeKg must not be null");
    }
}
