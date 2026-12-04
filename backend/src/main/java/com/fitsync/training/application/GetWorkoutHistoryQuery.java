package com.fitsync.training.application;

import java.util.UUID;

/**
 * The client's completed workouts of the last {@code days} days (FR-08), newest first.
 *
 * @param clientId from the token, never from the request (NFR-02)
 */
public record GetWorkoutHistoryQuery(UUID clientId, int days) {
}
