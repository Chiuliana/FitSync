package com.fitsync.coaching.domain;

import java.util.Set;

/**
 * Port: Training's exercise catalogue, as Coaching needs it. A template may use only exercises that exist; Coaching
 * does not own the catalogue, so it asks. Implemented in {@code coaching.infrastructure} over
 * {@code training.contracts}.
 */
public interface ExerciseCatalog {

    /** Those of {@code ids} that are not in the catalogue; empty when all exist. */
    Set<ExerciseId> unknownAmong(Set<ExerciseId> ids);
}
