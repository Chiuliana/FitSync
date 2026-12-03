package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientSuggestion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A suggestion in the coach's review queue (FR-18), with the client's email so the coach knows whose it is.
 * {@code weightKg} and {@code targetReps} are what the client will do; the engine's numbers are the proposed ones.
 */
public record ClientSuggestionView(UUID id, UUID clientId, String clientEmail, UUID exerciseId, String exerciseName,
                                   BigDecimal proposedWeightKg, int proposedReps, String reason, String status,
                                   BigDecimal weightKg, Integer targetReps, Instant createdAt, Instant reviewedAt) {

    static ClientSuggestionView of(ClientSuggestion s, String clientEmail) {
        return new ClientSuggestionView(s.id(), s.clientId().value(), clientEmail, s.exerciseId(), s.exerciseName(),
                s.proposedWeightKg(), s.proposedReps(), s.reason(), s.status(), s.weightKg(), s.targetReps(),
                s.createdAt(), s.reviewedAt());
    }
}
