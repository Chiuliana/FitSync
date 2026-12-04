package com.fitsync.reporting.application;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A client's day on one screen (FR-26): what they ate and drank, how they trained, and their weight.
 *
 * @param goal   CUT, BULK or MAINTAIN; {@code null} until the profile is filled in
 * @param weight the latest weigh-in in the 30 days up to {@code date}; {@code null} when there is none
 */
public record DashboardView(LocalDate date, String goal, Nutrition nutrition, Training training, Weight weight) {

    /**
     * @param targetKcal    {@code null} until the client sets a target, and so are the other targets
     * @param remainingKcal the target minus what was eaten; negative when the target was passed
     */
    public record Nutrition(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG,
                            Integer targetKcal, Integer remainingKcal, int waterMl, Integer targetWaterMl) {
    }

    public record Training(int workouts, int workingSets, BigDecimal volumeKg) {
    }

    public record Weight(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {
    }
}
