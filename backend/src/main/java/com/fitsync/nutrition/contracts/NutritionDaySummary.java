package com.fitsync.nutrition.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A client's day of eating and drinking in plain JDK types.
 *
 * @param meals         how many meal entries were logged; 0 means the client logged no food that day
 * @param targetKcal    the daily calorie target; {@code null} until the client sets a target
 * @param targetWaterMl the daily water target; {@code null} until the client sets a target
 */
public record NutritionDaySummary(LocalDate date, int meals, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG,
                                  BigDecimal fatG, int waterMl, Integer targetKcal, Integer targetWaterMl) {

    public NutritionDaySummary {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kcal, "kcal must not be null");
        Objects.requireNonNull(proteinG, "proteinG must not be null");
        Objects.requireNonNull(carbsG, "carbsG must not be null");
        Objects.requireNonNull(fatG, "fatG must not be null");
    }
}
