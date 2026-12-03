package com.fitsync.coaching.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A client's latest weigh-in and the 7-day moving average ending that day (FR-15, FR-18). */
public record BodyWeightReading(LocalDate date, BigDecimal kg, BigDecimal average7dKg) {
}
