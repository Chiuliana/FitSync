package com.fitsync.training.contracts;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Training's public view of progression suggestions, for the coach's review (FR-18). The caller (Coaching) checks
 * that the coach coaches the client; Training applies its own rules.
 */
public interface Suggestions {

    /** The proposed suggestions of these clients, the oldest first. */
    List<SuggestionSummary> proposedFor(Collection<UUID> clientIds);

    /**
     * Reviews one of the client's suggestions.
     *
     * @param decision {@code APPROVE}, {@code MODIFY} (with {@code weightKg} and {@code targetReps}) or {@code BLOCK}
     */
    ReviewOutcome review(UUID clientId, UUID suggestionId, String decision, BigDecimal weightKg, Integer targetReps);
}
