package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** A completed workout as Reporting needs it (from Training). */
public record WorkoutDone(LocalDate day, int workingSets, BigDecimal volumeKg) {

    public WorkoutDone {
        Objects.requireNonNull(day, "day must not be null");
        Objects.requireNonNull(volumeKg, "volumeKg must not be null");
    }
}
