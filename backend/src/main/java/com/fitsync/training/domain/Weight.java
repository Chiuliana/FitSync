package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * A weight in kilograms, exact to 0.01 kg. {@link BigDecimal} instead of {@code double}, because weights are
 * added and compared, and binary floating point cannot store values such as 0.1 exactly.
 * <p>
 * The value is always kept with two decimals, so {@code 2.5} and {@code 2.50} are the same weight.
 */
public record Weight(BigDecimal kg) implements ValueObject, Comparable<Weight> {

    public static final BigDecimal MAX_KG = new BigDecimal("1000");

    public Weight {
        Objects.requireNonNull(kg, "kg must not be null");
        if (kg.signum() < 0 || kg.compareTo(MAX_KG) > 0) {
            throw new IllegalArgumentException("Weight out of range: " + kg);
        }
        if (kg.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Weight more precise than 0.01 kg: " + kg);
        }
        kg = kg.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static Weight of(String kg) {
        return new Weight(new BigDecimal(kg));
    }

    /** A weight typed by a client: an error instead of an exception when it is missing, out of range or too precise. */
    public static Result<Weight> parse(BigDecimal raw) {
        if (raw == null || raw.signum() < 0 || raw.compareTo(MAX_KG) > 0 || raw.stripTrailingZeros().scale() > 2) {
            return Result.failure(TrainingErrors.SET_WEIGHT_INVALID);
        }
        return Result.success(new Weight(raw));
    }

    public boolean isPositive() {
        return kg.signum() > 0;
    }

    /**
     * Whether this weight can be reached with the given step, e.g. 102.5 kg with a 2.5 kg step, but not 101 kg.
     * Exact, because both values are {@link BigDecimal}s: there is no rounding error to hide a wrong weight.
     */
    public boolean isMultipleOf(Weight step) {
        if (!step.isPositive()) {
            throw new IllegalArgumentException("The step must be greater than zero: " + step);
        }
        return kg.remainder(step.kg).signum() == 0;
    }

    @Override
    public int compareTo(Weight other) {
        return kg.compareTo(other.kg);
    }

    @Override
    public String toString() {
        return kg.toPlainString() + " kg";
    }
}
