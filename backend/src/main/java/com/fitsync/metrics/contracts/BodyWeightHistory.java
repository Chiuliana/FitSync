package com.fitsync.metrics.contracts;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * A client's weigh-ins over a period, for other modules (FR-15). First reader: Reporting, for the weight trend of the
 * weekly, monthly and coach reports (FR-27). Separate from {@link BodyWeights}, so each reader depends only on the
 * question it asks.
 */
public interface BodyWeightHistory {

    /** Most days a call may cover. */
    int MAX_DAYS = 366;

    /**
     * The days from {@code from} to {@code to} (both included) on which the client weighed in, the oldest first.
     *
     * @throws IllegalArgumentException when {@code from} is after {@code to} or the period is longer than
     *                                  {@link #MAX_DAYS}
     */
    List<BodyWeightPoint> between(UUID clientId, LocalDate from, LocalDate to);
}
