package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Energy and macronutrients of an amount of food: kilocalories and grams of protein, carbohydrates and fat (FR-10).
 * <p>
 * {@link BigDecimal}, not {@code double}, for the same reason as {@code Weight} in Training: the values are added up
 * over meals and recipes, and binary floating point would make 0.1 + 0.2 ≠ 0.3. Every value is kept with two
 * decimals, so {@code 2.5} and {@code 2.50} are the same amount.
 */
public record Macros(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) implements ValueObject {

    public static final Macros ZERO = new Macros(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    public Macros {
        kcal = normalised(kcal, "kcal");
        proteinG = normalised(proteinG, "proteinG");
        carbsG = normalised(carbsG, "carbsG");
        fatG = normalised(fatG, "fatG");
    }

    public static Macros of(String kcal, String proteinG, String carbsG, String fatG) {
        return new Macros(new BigDecimal(kcal), new BigDecimal(proteinG), new BigDecimal(carbsG),
                new BigDecimal(fatG));
    }

    /** Protein, carbohydrates and fat together, in grams. */
    public BigDecimal totalGrams() {
        return proteinG.add(carbsG).add(fatG);
    }

    private static BigDecimal normalised(BigDecimal value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(name + " must not be negative: " + value);
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(name + " more precise than two decimals: " + value);
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
