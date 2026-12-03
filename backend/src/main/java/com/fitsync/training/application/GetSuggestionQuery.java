package com.fitsync.training.application;

import java.util.UUID;

/** Query FR-09: the client's current suggestion for the next workout on one catalogue exercise. */
public record GetSuggestionQuery(UUID clientId, UUID exerciseId) {
}
