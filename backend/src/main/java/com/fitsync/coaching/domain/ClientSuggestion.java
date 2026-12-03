package com.fitsync.coaching.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A client's progression suggestion as the coach reviews it (FR-18). Training owns suggestions; Coaching only reads
 * and reviews them through {@link SuggestionReviews}. {@code weightKg} and {@code targetReps} are what the client
 * will be shown (none when blocked); the engine's own numbers are {@code proposedWeightKg} and {@code proposedReps}.
 */
public record ClientSuggestion(UUID id, ClientId clientId, UUID exerciseId, String exerciseName,
                               BigDecimal proposedWeightKg, int proposedReps, String reason, String status,
                               BigDecimal weightKg, Integer targetReps, Instant createdAt, Instant reviewedAt) {
}
