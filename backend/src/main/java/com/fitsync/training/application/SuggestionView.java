package com.fitsync.training.application;

import com.fitsync.training.domain.ProgressionSuggestion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A progression suggestion in plain types for the web layer (FR-09); the logging screen pre-fills the next workout
 * with it.
 *
 * @param reason    why: {@code INCREASE}, {@code HOLD}, {@code TOO_HARD} or {@code DELOAD}
 * @param status    {@code PROPOSED} in Phase 1 until a newer workout replaces it
 * @param workoutId the completed workout it was computed from
 */
public record SuggestionView(UUID id, UUID exerciseId, BigDecimal weightKg, int targetReps, String reason,
                             String status, UUID workoutId, Instant createdAt) {

    static SuggestionView of(ProgressionSuggestion suggestion) {
        var target = suggestion.target();
        return new SuggestionView(suggestion.id().value(), suggestion.exerciseId().value(), target.weight().kg(),
                target.reps().value(), target.reason().name(), suggestion.status().name(),
                suggestion.basedOn().value(), suggestion.createdAt());
    }
}
