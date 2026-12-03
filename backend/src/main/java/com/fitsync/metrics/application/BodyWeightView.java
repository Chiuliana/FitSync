package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyWeight;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A weigh-in in plain types for the web layer (FR-14), with the 7-day average that ends on its day (FR-15).
 *
 * @param average7dKg the moving average including this weigh-in
 */
public record BodyWeightView(UUID id, LocalDate date, BigDecimal kg, BigDecimal average7dKg, Instant loggedAt) {

    static BodyWeightView of(BodyWeight weighIn, BigDecimal average7dKg) {
        return new BodyWeightView(weighIn.id().value(), weighIn.date().value(), weighIn.weight().value(),
                average7dKg, weighIn.loggedAt());
    }
}
