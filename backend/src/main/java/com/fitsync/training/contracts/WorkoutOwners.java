package com.fitsync.training.contracts;

import java.util.Optional;
import java.util.UUID;

/** Training's public answer to "whose completed workout is this?" (FR-18: a coach comments on a client's session). */
public interface WorkoutOwners {

    /** The client who completed the workout; empty when there is no such workout or it is still in progress. */
    Optional<UUID> ownerOfCompleted(UUID workoutId);
}
