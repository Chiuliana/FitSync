package com.fitsync.training.contracts;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Training's public view of a client's personal records (FR-08), for the friend comparison (FR-21). */
public interface PersonalRecords {

    /**
     * For each workout since {@code since}, how many exercises got a record in it that still stands (any kind:
     * maximum weight, estimated 1RM or volume). Workouts without one are left out.
     */
    Map<UUID, Integer> standingRecordsByWorkout(UUID clientId, Instant since);
}
