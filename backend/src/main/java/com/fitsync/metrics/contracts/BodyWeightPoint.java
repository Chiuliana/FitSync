package com.fitsync.metrics.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One weigh-in in plain JDK types.
 *
 * @param average7dKg the 7-day moving average ending on {@code date}
 */
public record BodyWeightPoint(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {

    public BodyWeightPoint {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kg, "kg must not be null");
        Objects.requireNonNull(average7dKg, "average7dKg must not be null");
    }
}
