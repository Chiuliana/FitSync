package com.fitsync.nutrition.contracts;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * What other modules may ask Nutrition about a client's days (FR-10, FR-12, FR-13). First reader: Reporting, for the
 * dashboard (FR-26) and the reports (FR-27).
 */
public interface NutritionDays {

    /** What the client ate and drank on {@code date}, and their targets; zeros when nothing was logged. */
    NutritionDaySummary day(UUID clientId, LocalDate date);

    /** The same for every day from {@code from} to {@code to}, both included, the oldest first, in one read. */
    List<NutritionDaySummary> days(UUID clientId, LocalDate from, LocalDate to);
}
