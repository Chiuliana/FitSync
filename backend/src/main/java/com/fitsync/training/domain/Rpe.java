package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Rate of Perceived Exertion: how hard a set felt, from 1 (very easy) to 10 (no repetition left), in steps of 0.5.
 * <p>
 * The progression engine compares it with exact limits ("RPE &ge; 9.5", "RPE &le; 8", specification, section 7),
 * so it is a {@link BigDecimal}: {@code 9.5} must never become {@code 9.4999...}.
 */
public record Rpe(BigDecimal value) implements ValueObject, Comparable<Rpe> {

    public static final BigDecimal MIN = BigDecimal.ONE;
    public static final BigDecimal MAX = BigDecimal.TEN;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    public Rpe {
        Objects.requireNonNull(value, "value must not be null");
        if (value.compareTo(MIN) < 0 || value.compareTo(MAX) > 0) {
            throw new IllegalArgumentException("RPE must be between 1 and 10: " + value);
        }
        // A multiple of 0.5 is a whole number once doubled: 8.5 × 2 = 17, but 8.3 × 2 = 16.6.
        if (value.multiply(TWO).stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("RPE goes in steps of 0.5: " + value);
        }
        value = value.setScale(1, RoundingMode.UNNECESSARY);
    }

    public static Rpe of(String value) {
        return new Rpe(new BigDecimal(value));
    }

    /** An RPE typed by a client: an error instead of an exception when it is out of range or not in half steps. */
    public static Result<Rpe> parse(BigDecimal raw) {
        if (raw == null || raw.compareTo(MIN) < 0 || raw.compareTo(MAX) > 0
                || raw.multiply(TWO).stripTrailingZeros().scale() > 0) {
            return Result.failure(TrainingErrors.SET_RPE_INVALID);
        }
        return Result.success(new Rpe(raw));
    }

    @Override
    public int compareTo(Rpe other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return "RPE " + value.toPlainString();
    }
}
