package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * <b>Abstract Factory pattern, a product</b>: how a goal divides its calories into protein, fat and carbohydrates
 * (FR-12).
 * <ul>
 *   <li><b>Protein</b> by body weight, because muscle needs it whatever the calories: more on a cut, where it protects
 *   muscle in the deficit (ISSN position stand: 1.4–2.0 g/kg, more when dieting);</li>
 *   <li><b>fat</b> as a share of the calories, enough for hormones (20–35 %);</li>
 *   <li><b>carbohydrates</b> fill the rest, the fuel for training.</li>
 * </ul>
 * 1 g of protein or carbohydrate gives 4 kcal, 1 g of fat 9 kcal. The carbohydrates are worked out from the rounded
 * protein and fat, so the three always add up to the target, within the rounding of a few kcal.
 *
 * @param proteinGPerKg grams of protein per kg of body weight
 * @param fatShare      the share of the calories from fat, e.g. {@code 0.25}
 */
public record MacroSplit(BigDecimal proteinGPerKg, BigDecimal fatShare) implements ValueObject {

    static final int KCAL_PER_G_PROTEIN = 4;
    static final int KCAL_PER_G_CARBS = 4;
    static final int KCAL_PER_G_FAT = 9;

    public MacroSplit {
        Objects.requireNonNull(proteinGPerKg, "proteinGPerKg must not be null");
        Objects.requireNonNull(fatShare, "fatShare must not be null");
        if (proteinGPerKg.signum() <= 0 || proteinGPerKg.compareTo(new BigDecimal("4")) > 0) {
            throw new IllegalArgumentException("Protein must be more than 0 and at most 4 g/kg: " + proteinGPerKg);
        }
        if (fatShare.signum() <= 0 || fatShare.compareTo(new BigDecimal("0.5")) > 0) {
            throw new IllegalArgumentException("The fat share must be more than 0 and at most 0.5: " + fatShare);
        }
    }

    public static MacroSplit of(String proteinGPerKg, String fatShare) {
        return new MacroSplit(new BigDecimal(proteinGPerKg), new BigDecimal(fatShare));
    }

    /** The grams of each macronutrient for {@code kcal} calories and a body of {@code weightKg}. */
    public MacroGrams split(int kcal, BigDecimal weightKg) {
        int protein = round(proteinGPerKg.multiply(weightKg));
        int fat = round(BigDecimal.valueOf(kcal).multiply(fatShare).divide(BigDecimal.valueOf(KCAL_PER_G_FAT), 10,
                RoundingMode.HALF_UP));
        int carbKcal = kcal - protein * KCAL_PER_G_PROTEIN - fat * KCAL_PER_G_FAT;
        int carbs = Math.max(0, round(BigDecimal.valueOf(carbKcal).divide(BigDecimal.valueOf(KCAL_PER_G_CARBS), 10,
                RoundingMode.HALF_UP)));
        return new MacroGrams(protein, carbs, fat);
    }

    /** Whole grams of each macronutrient. */
    public record MacroGrams(int proteinG, int carbsG, int fatG) {
    }

    private static int round(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
