package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * One row of a report: a day of a weekly report, a week of a monthly one.
 *
 * @param averageKcal    over the days with food logged; {@code null} when there were none
 * @param averageWaterMl over the days with water logged; {@code null} when there were none
 * @param weightKg       the 7-day average of the row's last weigh-in; {@code null} without a weigh-in
 */
public record ReportRow(String label, Period period, int workouts, int workingSets, BigDecimal volumeKg,
                        BigDecimal averageKcal, Integer averageWaterMl, BigDecimal weightKg) {

    public ReportRow {
        Objects.requireNonNull(label, "label must not be null");
        Objects.requireNonNull(period, "period must not be null");
        Objects.requireNonNull(volumeKg, "volumeKg must not be null");
    }
}
