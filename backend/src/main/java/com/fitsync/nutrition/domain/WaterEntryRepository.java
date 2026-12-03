package com.fitsync.nutrition.domain;

import java.util.List;

/** Port: where water entries are kept (FR-13). */
public interface WaterEntryRepository {

    void add(WaterEntry entry);

    /** The client's entries for one day, in the order they were logged. */
    List<WaterEntry> findByOwnerAndDate(ClientId owner, LogDate date);
}
