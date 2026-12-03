package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * <b>Abstract Factory pattern, a product</b>: how far from the maintenance calories (TDEE) a goal eats (FR-12).
 * <p>
 * A cut eats less than it burns, a bulk more. A deficit never goes below the BMR, the energy of a body at complete
 * rest: for a sedentary client, −20 % of the TDEE would drop below it (1.2 × 0.8 = 0.96 of the BMR), and eating less
 * than that costs muscle, not only fat.
 *
 * @param percent the change from the TDEE, e.g. {@code -20} for a 20 % deficit, {@code 10} for a 10 % surplus
 */
public record CalorieAdjustment(BigDecimal percent) implements ValueObject {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public CalorieAdjustment {
        Objects.requireNonNull(percent, "percent must not be null");
        if (percent.compareTo(new BigDecimal("-50")) < 0 || percent.compareTo(new BigDecimal("50")) > 0) {
            throw new IllegalArgumentException("A calorie adjustment is between -50 % and +50 %: " + percent);
        }
    }

    public static CalorieAdjustment of(String percent) {
        return new CalorieAdjustment(new BigDecimal(percent));
    }

    /** The day's calorie target: the TDEE changed by {@link #percent()}, rounded half up, never below the BMR. */
    public int targetKcal(EnergyExpenditure energy) {
        var factor = BigDecimal.ONE.add(percent.divide(HUNDRED));
        int adjusted = BigDecimal.valueOf(energy.tdeeKcal()).multiply(factor)
                .setScale(0, RoundingMode.HALF_UP).intValueExact();
        return Math.max(adjusted, energy.bmrKcal());
    }
}
