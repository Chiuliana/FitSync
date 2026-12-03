package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.Grams;
import com.fitsync.nutrition.domain.MealEntry;
import com.fitsync.nutrition.domain.RecipeId;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A meal entry in plain types for the web layer (FR-10).
 *
 * @param source {@code FOOD}, {@code RECIPE} or {@code MANUAL}; {@code foodId} / {@code recipeId} are set to match
 * @param grams  {@code null} for a manual entry logged without an amount
 */
public record MealView(UUID id, LocalDate date, String mealType, String source, UUID foodId, UUID recipeId,
                       String name, BigDecimal grams, MacrosView macros, Instant loggedAt) {

    static MealView of(MealEntry entry) {
        return new MealView(entry.id().value(), entry.date().value(), entry.mealType().name(), entry.source().name(),
                entry.foodId().map(FoodId::value).orElse(null), entry.recipeId().map(RecipeId::value).orElse(null),
                entry.name(), entry.grams().map(Grams::value).orElse(null), MacrosView.of(entry.macros()),
                entry.loggedAt());
    }
}
