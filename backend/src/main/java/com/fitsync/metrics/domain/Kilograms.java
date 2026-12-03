package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * A body weight, exact to 0.01 kg, from {@value #MIN} to {@value #MAX} kg (FR-14). Bathroom scales show 0.1 or
 * 0.05 kg; the range covers every adult and refuses typing mistakes such as 7.5 instead of 75.
 */
public record Kilograms(BigDecimal value) implements ValueObject, Comparable<Kilograms> {

    public static final int MIN = 20;
    public static final int MAX = 400;

    public Kilograms {
        Objects.requireNonNull(value, "value must not be null");
        if (!isValid(value)) {
            throw new IllegalArgumentException("A body weight must be " + MIN + " to " + MAX
                    + " kg with at most two decimals: " + value);
        }
        value = value.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static Kilograms of(String value) {
        return new Kilograms(new BigDecimal(value));
    }

    /** A weight typed by a client: an error instead of an exception when it is missing or out of range. */
    public static Result<Kilograms> parse(BigDecimal raw) {
        return raw != null && isValid(raw)
                ? Result.success(new Kilograms(raw))
                : Result.failure(MetricsErrors.WEIGHT_INVALID);
    }

    private static boolean isValid(BigDecimal value) {
        return value.compareTo(BigDecimal.valueOf(MIN)) >= 0 && value.compareTo(BigDecimal.valueOf(MAX)) <= 0
                && value.stripTrailingZeros().scale() <= 2;
    }

    @Override
    public int compareTo(Kilograms other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toPlainString() + " kg";
    }
}
