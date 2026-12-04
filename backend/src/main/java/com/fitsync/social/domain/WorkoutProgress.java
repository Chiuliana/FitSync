package com.fitsync.social.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A completed workout, as Social shows it to the people allowed to see it (FR-20). */
public record WorkoutProgress(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg,
                              int personalRecords) {

    /** A workout without a standing personal record. */
    public WorkoutProgress(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg) {
        this(id, completedAt, exercises, workingSets, volumeKg, 0);
    }

    public WorkoutProgress {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(completedAt, "completedAt must not be null");
        Objects.requireNonNull(volumeKg, "volumeKg must not be null");
    }
}
