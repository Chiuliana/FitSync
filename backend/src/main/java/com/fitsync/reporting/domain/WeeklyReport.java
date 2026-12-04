package com.fitsync.reporting.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * <b>Template Method – a Concrete Class.</b> The client's own week, Monday to Sunday, one row per day (FR-27). Its
 * notes look at the days: how many had training and food logged, and which day had the most volume.
 */
public final class WeeklyReport extends ReportGenerator {

    public WeeklyReport(WorkoutLog workouts, WeightLog weights, NutritionLog nutrition) {
        super(workouts, weights, nutrition);
    }

    @Override
    protected String kind() {
        return "WEEKLY";
    }

    @Override
    protected Period period(LocalDate date) {
        return ReportPeriod.WEEK.around(date);
    }

    @Override
    protected List<Period> rows(Period period) {
        return ReportPeriod.WEEK.rows(period);
    }

    @Override
    protected String rowLabel(Period row) {
        return ReportText.dayOfWeek(row.from());
    }

    @Override
    protected String title(Period period) {
        return "Weekly report: " + ReportText.range(period);
    }

    @Override
    protected List<String> notes(ClientHistory history) {
        List<String> notes = new ArrayList<>();
        notes.add("You trained on " + history.trainingDays() + " of 7 days and logged food on "
                + history.daysWithFood() + " of 7 days.");
        history.period().days().stream()
                .map(day -> history.within(Period.day(day)))
                .filter(day -> day.volumeKg().signum() > 0)
                .max(Comparator.comparing(ClientHistory::volumeKg))
                .ifPresent(best -> notes.add("Your biggest day was " + ReportText.dayOfWeek(best.period().from())
                        + ", with " + ReportText.kg(best.volumeKg()) + " lifted."));
        return notes;
    }
}
