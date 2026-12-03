package com.fitsync.training.contracts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A completed workout as other modules see it (FR-18): only JDK types.
 *
 * @param workingSets how many working sets; warm-ups do not count
 * @param volumeKg    the sum of weight × reps over the working sets
 */
public record WorkoutSummary(UUID id, Instant startedAt, Instant completedAt, int exercises, int workingSets,
                             BigDecimal volumeKg) {
}
