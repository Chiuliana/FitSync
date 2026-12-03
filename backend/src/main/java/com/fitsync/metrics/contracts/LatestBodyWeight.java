package com.fitsync.metrics.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * A client's most recent weigh-in, in plain JDK types so a reader needs nothing else from Body Metrics.
 *
 * @param kg          the weight on {@code date}
 * @param average7dKg the 7-day moving average ending on {@code date}: steadier than one weigh-in, which can be off
 *                    by a kilogram because of water and salt
 */
public record LatestBodyWeight(UUID clientId, LocalDate date, BigDecimal kg, BigDecimal average7dKg) {

    public LatestBodyWeight {
        Objects.requireNonNull(clientId, "clientId must not be null");
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(kg, "kg must not be null");
        Objects.requireNonNull(average7dKg, "average7dKg must not be null");
    }
}
