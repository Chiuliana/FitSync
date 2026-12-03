package com.fitsync.training.contracts;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Training's public view of its exercise catalogue (FR-04), for the other modules: Coaching checks that a plan uses
 * real exercises (FR-16).
 */
public interface Exercises {

    /** The exercises among {@code ids} that exist; unknown ids are left out. */
    List<ExerciseSummary> find(Collection<UUID> ids);
}
