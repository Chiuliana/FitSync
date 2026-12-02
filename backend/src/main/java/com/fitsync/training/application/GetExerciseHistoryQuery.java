package com.fitsync.training.application;

import java.util.UUID;

/** Query FR-08: the client's history and maximum-weight record on one catalogue exercise. */
public record GetExerciseHistoryQuery(UUID clientId, UUID exerciseId) {
}
