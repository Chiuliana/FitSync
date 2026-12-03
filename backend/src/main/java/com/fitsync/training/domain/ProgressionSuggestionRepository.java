package com.fitsync.training.domain;

import java.util.Optional;

/** Port: where progression suggestions are kept (FR-09). */
public interface ProgressionSuggestionRepository {

    /** The client's newest suggestion on the exercise, whatever its status; empty before the first one. */
    Optional<ProgressionSuggestion> findLatest(ClientId client, ExerciseId exercise);

    /** Inserts a new suggestion or replaces the stored one with the same id. */
    void save(ProgressionSuggestion suggestion);
}
