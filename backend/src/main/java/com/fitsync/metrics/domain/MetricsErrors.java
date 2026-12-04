package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.DomainError;

/** The Body Metrics module's errors, each with a stable code the web layer and the client can rely on. */
public final class MetricsErrors {

    /** The longest history asked for at once: a year of daily points. */
    public static final int MAX_RANGE_DAYS = 366;

    public static final DomainError WEIGHT_INVALID =
            new DomainError("metrics.weight.invalid",
                    "The weight must be " + Kilograms.MIN + " to " + Kilograms.MAX + " kg, with at most two decimals");

    public static final DomainError DATE_INVALID =
            new DomainError("metrics.date.invalid",
                    "The day must be given, at most one day ahead and at most " + WeighInDate.MAX_DAYS_BACK
                            + " days ago");

    public static final DomainError RANGE_INVALID =
            new DomainError("metrics.range.invalid",
                    "The period must start on or before its end and be at most " + MAX_RANGE_DAYS
                            + " days long");

    public static final DomainError MEASUREMENT_EMPTY =
            new DomainError("metrics.measurement.empty", "Give at least one of waist, chest, arm or thigh");

    public static final DomainError MEASUREMENT_INVALID =
            new DomainError("metrics.measurement.invalid", "Each measurement must be 10 to 300 cm");

    private MetricsErrors() {
    }
}
