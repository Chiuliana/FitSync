package com.fitsync.coaching.domain;

import java.util.Optional;
import java.util.UUID;

/** Port: who completed a workout, as Training knows it (FR-18). */
public interface WorkoutOwnership {

    Optional<ClientId> ownerOfCompleted(UUID workoutId);
}
