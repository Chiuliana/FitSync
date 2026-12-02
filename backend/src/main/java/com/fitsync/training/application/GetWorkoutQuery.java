package com.fitsync.training.application;

import java.util.UUID;

/** Read one of the client's workouts; {@code clientId} comes from the access token (NFR-02). */
public record GetWorkoutQuery(UUID clientId, UUID workoutId) {
}
