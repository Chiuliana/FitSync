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
/**
 * A progression suggestion as the API shows it (FR-09, FR-18). {@code weightKg} and {@code targetReps} are what the
 * client should do next time: the coach's numbers when modified, none when blocked (the next workout is not
 * prefilled). The engine's own numbers stay in {@code proposedWeightKg} and {@code proposedReps}.
 */
public record SuggestionView(UUID id, UUID clientId, UUID exerciseId, BigDecimal weightKg, Integer targetReps,
                             String reason, String status, UUID workoutId, Instant createdAt,
                             BigDecimal proposedWeightKg, int proposedReps, Instant reviewedAt) {

    static SuggestionView of(ProgressionSuggestion suggestion) {
        var proposed = suggestion.target();
        var forClient = suggestion.targetForClient();
        return new SuggestionView(suggestion.id().value(), suggestion.clientId().value(),
                suggestion.exerciseId().value(), forClient.map(target -> target.weight().kg()).orElse(null),
                forClient.map(target -> target.reps().value()).orElse(null), proposed.reason().name(),
                suggestion.status().name(), suggestion.basedOn().value(), suggestion.createdAt(),
                proposed.weight().kg(), proposed.reps().value(), suggestion.reviewedAt().orElse(null));
    }
}
