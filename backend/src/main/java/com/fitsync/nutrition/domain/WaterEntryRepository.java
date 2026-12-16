package com.fitsync.nutrition.domain;

import java.util.List;

/** Port: where water entries are kept (FR-13). */
public interface WaterEntryRepository {

    void add(WaterEntry entry);

    /** The client's entries for one day, in the order they were logged. */
    List<WaterEntry> findByOwnerAndDate(ClientId owner, LogDate date);

    /** The client's entries from {@code from} to {@code to}, both included, in the order they were logged. */
    List<WaterEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to);
}
