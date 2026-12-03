package com.fitsync.nutrition.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * One of the client's days (FR-10, FR-13): the totals, the totals per meal (all four, in the order of the day, zero
 * when nothing was logged), and every entry. The targets join in step 9 (FR-12, FR-13).
 */
public record NutritionDayView(LocalDate date, MacrosView total, Map<String, MacrosView> byMealType,
                               List<MealView> meals, int waterMl, List<WaterView> water) {
}
