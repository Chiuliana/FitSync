package com.fitsync.nutrition.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * How much water a client should drink in a day (FR-13): 35 ml per kg of body weight, the common rule of thumb
 * (30–35 ml/kg), rounded to the nearest 100 ml so the number is easy to follow, and kept between
 * {@value #MIN_ML} and {@value #MAX_ML} ml so a very light or very heavy body gets a sensible amount.
 * Food already brings some water; this is what to drink.
 */
public final class WaterTarget {

    static final BigDecimal ML_PER_KG = new BigDecimal("35");
    public static final int MIN_ML = 1500;
    public static final int MAX_ML = 4000;
    private static final BigDecimal STEP = new BigDecimal("100");

    /** The day's water target, in ml, for a body of {@code weightKg}. */
    public static int forWeight(BigDecimal weightKg) {
        Objects.requireNonNull(weightKg, "weightKg must not be null");
        int ml = weightKg.multiply(ML_PER_KG).divide(STEP, 0, RoundingMode.HALF_UP).multiply(STEP).intValueExact();
        return Math.clamp(ml, MIN_ML, MAX_ML);
    }

    private WaterTarget() {
    }
}
