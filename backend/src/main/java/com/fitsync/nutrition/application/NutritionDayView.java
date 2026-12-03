package com.fitsync.nutrition.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * One of the client's days (FR-10, FR-12, FR-13): the totals, the totals per meal (all four, in the order of the day,
 * zero when nothing was logged), every entry, and how the day compares with the client's targets.
 *
 * @param target {@code null} until the client sets a daily target
 */
public record NutritionDayView(LocalDate date, MacrosView total, Map<String, MacrosView> byMealType,
                               List<MealView> meals, int waterMl, List<WaterView> water, TargetView target) {

    /**
     * The daily targets, and what is left of them: a negative {@code remainingKcal} means the target was passed.
     */
    public record TargetView(int kcal, int proteinG, int carbsG, int fatG, int waterMl, int remainingKcal,
                             int remainingWaterMl) {
    }
}
