package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A client's day of eating and drinking (from Nutrition).
 *
 * @param targetKcal    {@code null} until the client sets a target
 * @param targetWaterMl {@code null} until the client sets a target
 */
public record NutritionDay(LocalDate date, int meals, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG,
                           BigDecimal fatG, int waterMl, Integer targetKcal, Integer targetWaterMl) {

    /** How far from the calorie target a day may be and still count as on target: 10% either way. */
    static final BigDecimal ON_TARGET_TOLERANCE = new BigDecimal("0.10");

    public NutritionDay {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kcal, "kcal must not be null");
        Objects.requireNonNull(proteinG, "proteinG must not be null");
        Objects.requireNonNull(carbsG, "carbsG must not be null");
        Objects.requireNonNull(fatG, "fatG must not be null");
    }

    /** Whether the client logged any food: a day with nothing logged says nothing about how they ate. */
    public boolean logged() {
        return meals > 0;
    }

    /** Logged, with a target, and within 10% of it. */
    public boolean onCalorieTarget() {
        if (!logged() || targetKcal == null) {
            return false;
        }
        var target = BigDecimal.valueOf(targetKcal);
        var allowed = target.multiply(ON_TARGET_TOLERANCE).setScale(0, RoundingMode.HALF_UP);
        return kcal.subtract(target).abs().compareTo(allowed) <= 0;
    }
}
