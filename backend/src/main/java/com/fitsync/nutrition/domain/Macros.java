package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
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

    /** Macros typed by a client: an error instead of an exception when one is missing, negative or too precise. */
    public static Result<Macros> parse(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
        for (var value : new BigDecimal[] {kcal, proteinG, carbsG, fatG}) {
            if (value == null || value.signum() < 0 || value.stripTrailingZeros().scale() > 2) {
                return Result.failure(NutritionErrors.MACROS_INVALID);
            }
        }
        return Result.success(new Macros(kcal, proteinG, carbsG, fatG));
    }

    /** These macros and {@code other} together, e.g. two ingredients of a recipe (FR-11). */
    public Macros plus(Macros other) {
        return new Macros(kcal.add(other.kcal), proteinG.add(other.proteinG), carbsG.add(other.carbsG),
                fatG.add(other.fatG));
    }

    /**
     * These macros multiplied by {@code factor}, each rounded to two decimals (half up): 40 g of a food is its values
     * per 100 g times 0.4. Rounding each portion, not only the total, keeps every stored and shown value exact to
     * 0.01; the difference to the unrounded total is at most 0.005 per ingredient.
     */
    public Macros times(BigDecimal factor) {
        Objects.requireNonNull(factor, "factor must not be null");
        if (factor.signum() < 0) {
            throw new IllegalArgumentException("factor must not be negative: " + factor);
        }
        return new Macros(scaled(kcal, factor), scaled(proteinG, factor), scaled(carbsG, factor),
                scaled(fatG, factor));
    }

    /** Protein, carbohydrates and fat together, in grams. */
    public BigDecimal totalGrams() {
        return proteinG.add(carbsG).add(fatG);
    }

    private static BigDecimal scaled(BigDecimal value, BigDecimal factor) {
        return value.multiply(factor).setScale(2, RoundingMode.HALF_UP);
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
