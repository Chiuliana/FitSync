package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Coaching's view of the progression suggestions Training makes (FR-18). Coaching decides who may review (the
 * client's active coach); Training decides what a review may change.
 */
public interface SuggestionReviews {

    /** The suggestions of these clients still waiting for a review, the oldest first. */
    List<ClientSuggestion> proposedFor(Collection<ClientId> clients);

    /**
     * Approves, modifies or blocks one of the client's suggestions.
     *
     * @param decision {@code APPROVE}, {@code MODIFY} (with {@code weightKg} and {@code targetReps}) or {@code BLOCK}
     */
    Result<ClientSuggestion> review(ClientId client, UUID suggestionId, String decision, BigDecimal weightKg,
                                    Integer targetReps);
}
