package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.DailyTarget;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * A client's daily targets in plain types for the web layer (FR-12, FR-13), with what they were worked out from.
 *
 * @param weightKg the weight used: the 7-day average at the time
 * @param bmrKcal  the energy burned at rest, from the formula
 * @param tdeeKcal the energy burned in a day with the activity level: the calories that keep the weight
 */
public record DailyTargetView(String goal, String formula, BigDecimal bodyFatPercent, BigDecimal weightKg,
                              int bmrKcal, int tdeeKcal, int kcal, int proteinG, int carbsG, int fatG, int waterMl,
                              Instant calculatedAt) {

    static DailyTargetView of(DailyTarget daily) {
        var target = daily.target();
        return new DailyTargetView(daily.goal().name(), daily.formula().name(),
                daily.bodyFatPercent().orElse(null), daily.weightKg(), daily.energy().bmrKcal(),
                daily.energy().tdeeKcal(), target.kcal(), target.proteinG(), target.carbsG(), target.fatG(),
                daily.waterMl(), daily.calculatedAt());
    }
}
