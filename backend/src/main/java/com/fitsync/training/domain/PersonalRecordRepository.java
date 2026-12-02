package com.fitsync.training.domain;

import java.util.List;
import java.util.Optional;

/** Port: where personal records are kept (FR-08). */
public interface PersonalRecordRepository {

    Optional<PersonalRecord> findById(PersonalRecordId id);

    /** All the client's records, for any exercise and kind. */
    List<PersonalRecord> findByClient(ClientId client);

    /** Inserts a new record or replaces the stored one with the same id. */
    void save(PersonalRecord record);
}
