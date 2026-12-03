package com.fitsync.training.contracts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A progression suggestion as other modules see it (FR-09, FR-18): only JDK types; reason and status are names.
 * {@code weightKg} and {@code targetReps} are what the client will be shown (none when blocked); the engine's own
 * numbers are {@code proposedWeightKg} and {@code proposedReps}.
 */
public record SuggestionSummary(UUID id, UUID clientId, UUID exerciseId, String exerciseName,
                                BigDecimal proposedWeightKg, int proposedReps, String reason, String status,
                                BigDecimal weightKg, Integer targetReps, Instant createdAt, Instant reviewedAt) {
}
