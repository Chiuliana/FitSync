package com.fitsync.training.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Port: where progression suggestions are kept (FR-09). */
public interface ProgressionSuggestionRepository {

    /** The client's newest suggestion on the exercise, whatever its status; empty before the first one. */
    Optional<ProgressionSuggestion> findLatest(ClientId client, ExerciseId exercise);

    Optional<ProgressionSuggestion> findById(ProgressionSuggestionId id);

    /** The proposed suggestions of these clients, waiting for their coach (FR-18), the oldest first. */
    List<ProgressionSuggestion> findProposedByClients(Collection<ClientId> clients);

    /** Inserts a new suggestion or replaces the stored one with the same id. */
    void save(ProgressionSuggestion suggestion);
}
