package com.fitsync.training.application;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A coach's review of one of the client's proposed suggestions (FR-18). Coaching has already checked that the coach
 * coaches this client. {@code weightKg} and {@code targetReps} are needed only to modify.
 */
public record ReviewSuggestionRequest(UUID clientId, UUID suggestionId, String decision, BigDecimal weightKg,
                                      Integer targetReps) {
}
