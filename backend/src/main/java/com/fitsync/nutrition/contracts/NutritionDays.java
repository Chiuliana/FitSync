package com.fitsync.nutrition.contracts;

import java.time.LocalDate;
import java.util.UUID;

/**
 * What other modules may ask Nutrition about a client's day (FR-10, FR-12, FR-13). First reader: Reporting, for the
 * dashboard (FR-26) and the reports (FR-27).
 */
public interface NutritionDays {

    /** What the client ate and drank on {@code date}, and their targets; zeros when nothing was logged. */
    NutritionDaySummary day(UUID clientId, LocalDate date);
}
