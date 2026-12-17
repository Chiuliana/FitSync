package com.fitsync.training.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Port: where progression suggestions are kept (FR-09).
 * <p>
 * The {@code ...ForChange} methods load a suggestion to change it, and keep every other change to it waiting until the
 * transaction ends. A coach may review a suggestion (FR-18) at the moment the client's next workout replaces it:
 * without the wait, the second one would save its old copy over the first one's decision. They must be called inside
 * the transaction that saves the suggestion.
 */
public interface ProgressionSuggestionRepository {

    /** The client's newest suggestion on the exercise, whatever its status; empty before the first one. */
    Optional<ProgressionSuggestion> findLatest(ClientId client, ExerciseId exercise);

    /** The same suggestion as {@link #findLatest}, to replace it with a newer one. */
    Optional<ProgressionSuggestion> findLatestForChange(ClientId client, ExerciseId exercise);

    Optional<ProgressionSuggestion> findById(ProgressionSuggestionId id);

    /** One suggestion, to review it. */
    Optional<ProgressionSuggestion> findForChange(ProgressionSuggestionId id);

    /** The proposed suggestions of these clients, waiting for their coach (FR-18), the oldest first. */
    List<ProgressionSuggestion> findProposedByClients(Collection<ClientId> clients);

    /** Inserts a new suggestion or replaces the stored one with the same id. */
    void save(ProgressionSuggestion suggestion);
}
