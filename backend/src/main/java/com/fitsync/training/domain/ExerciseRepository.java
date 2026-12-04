package com.fitsync.training.domain;

import java.util.List;
import java.util.Optional;

/** Port: the exercise catalogue. Read-only in Phase 1, because the catalogue comes from a seed. */
public interface ExerciseRepository {

    /** Every exercise, sorted by name. */
    List<Exercise> findAll();

    Optional<Exercise> findById(ExerciseId id);

    /** Adds the exercise to the catalogue or replaces it (FR-29: the administrator's catalogue). */
    void save(Exercise exercise);
}
