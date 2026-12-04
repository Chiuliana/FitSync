package com.fitsync.social.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** A client's latest weigh-in, as Social shows it to the people allowed to see it (FR-20). */
public record WeightProgress(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {

    public WeightProgress {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kg, "kg must not be null");
        Objects.requireNonNull(average7dKg, "average7dKg must not be null");
    }
}
