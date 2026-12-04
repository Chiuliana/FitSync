package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** A weigh-in and the 7-day average ending on its day (from Body Metrics). */
public record WeighIn(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {

    public WeighIn {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kg, "kg must not be null");
        Objects.requireNonNull(average7dKg, "average7dKg must not be null");
    }
}
