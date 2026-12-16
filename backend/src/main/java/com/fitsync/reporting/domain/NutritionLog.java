package com.fitsync.reporting.domain;

import java.time.LocalDate;
import java.util.List;

/** Port: a client's days of eating and drinking (Nutrition). */
public interface NutritionLog {

    /** One day; zeros when nothing was logged. */
    NutritionDay day(UserId client, LocalDate date);

    /** Every day of {@code period}, the oldest first; zeros when nothing was logged. */
    List<NutritionDay> daysIn(UserId client, Period period);
}
