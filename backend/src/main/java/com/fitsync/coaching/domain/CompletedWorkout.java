package com.fitsync.coaching.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A client's completed workout as the coach sees it (FR-18); Training owns workouts, Coaching reads them through
 * {@link TrainingLog}.
 *
 * @param workingSets warm-ups do not count
 * @param volumeKg    the sum of weight × reps over the working sets
 */
public record CompletedWorkout(UUID id, Instant completedAt, int exercises, int workingSets, BigDecimal volumeKg) {
}
