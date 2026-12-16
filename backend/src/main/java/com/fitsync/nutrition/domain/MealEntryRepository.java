package com.fitsync.nutrition.domain;

import java.util.List;

/** Port: where meal entries are kept (FR-10). */
public interface MealEntryRepository {

    void add(MealEntry entry);

    /** The client's entries for one day, in the order they were logged. */
    List<MealEntry> findByOwnerAndDate(ClientId owner, LogDate date);

    /** The client's entries from {@code from} to {@code to}, both included, in the order they were logged. */
    List<MealEntry> findByOwnerBetween(ClientId owner, LogDate from, LogDate to);
}
