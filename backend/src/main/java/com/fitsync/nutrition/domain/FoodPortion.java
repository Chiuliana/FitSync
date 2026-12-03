package com.fitsync.nutrition.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * <b>Composite pattern, a Leaf</b>: an amount of one food, e.g. 40 g of rolled oats (FR-11). It has no parts: its
 * macros are the food's values per 100 g, scaled to the amount.
 */
public record FoodPortion(Food food, Grams weight) implements NutritionItem {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public FoodPortion {
        Objects.requireNonNull(food, "food must not be null");
        Objects.requireNonNull(weight, "weight must not be null");
    }

    @Override
    public Macros macros() {
        return food.per100g().times(weight.value().divide(HUNDRED, 4, RoundingMode.UNNECESSARY));
    }
}
