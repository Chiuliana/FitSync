package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.Food;
import java.math.BigDecimal;
import java.util.UUID;

/** A food of the catalogue in plain types for the web layer; all values are per 100 g (FR-10). */
public record FoodView(UUID id, String name, BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG,
                       BigDecimal fatG) {

    static FoodView of(Food food) {
        var per100g = food.per100g();
        return new FoodView(food.id().value(), food.name(), per100g.kcal(), per100g.proteinG(), per100g.carbsG(),
                per100g.fatG());
    }
}
