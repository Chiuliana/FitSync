package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * An amount of food in grams, exact to 0.01 g, greater than zero and at most {@value #MAX} g (FR-10, FR-11). A recipe
 * that makes a whole pot fits; a typing mistake such as 15000 instead of 150 is refused.
 */
public record Grams(BigDecimal value) implements ValueObject, Comparable<Grams> {

    public static final int MAX = 10_000;
    private static final BigDecimal MAX_VALUE = BigDecimal.valueOf(MAX);

    public Grams {
        Objects.requireNonNull(value, "value must not be null");
        if (!isValid(value)) {
            throw new IllegalArgumentException("Grams must be greater than 0 and at most " + MAX
                    + ", with at most two decimals: " + value);
        }
        value = value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static Grams of(String value) {
        return new Grams(new BigDecimal(value));
    }

    /** An amount typed by a client: an error instead of an exception when it is missing or out of range. */
    public static Result<Grams> parse(BigDecimal raw) {
        return raw != null && isValid(raw)
                ? Result.success(new Grams(raw))
                : Result.failure(NutritionErrors.GRAMS_INVALID);
    }

    private static boolean isValid(BigDecimal value) {
        return value.signum() > 0 && value.compareTo(MAX_VALUE) <= 0 && value.stripTrailingZeros().scale() <= 2;
    }

    @Override
    public int compareTo(Grams other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toPlainString() + " g";
    }
}
