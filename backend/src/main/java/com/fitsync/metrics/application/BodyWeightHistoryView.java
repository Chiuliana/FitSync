package com.fitsync.metrics.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A client's weight over a period, one point per day, ready to draw (FR-15).
 *
 * @param days every day from {@code from} to {@code to}: the weigh-in ({@code null} when the client did not weigh
 *             in) and the 7-day average ({@code null} when the whole week had no weigh-in)
 */
public record BodyWeightHistoryView(LocalDate from, LocalDate to, List<DayView> days) {

    public record DayView(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {
    }
}
