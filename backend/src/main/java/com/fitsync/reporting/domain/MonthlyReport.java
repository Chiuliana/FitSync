package com.fitsync.reporting.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * <b>Template Method – a Concrete Class.</b> The client's own calendar month, one row per week (FR-27). Its notes
 * look at the month as a whole: the weight trend and the strongest week.
 */
public final class MonthlyReport extends ReportGenerator {

    public MonthlyReport(WorkoutLog workouts, WeightLog weights, NutritionLog nutrition) {
        super(workouts, weights, nutrition);
    }

    @Override
    protected String kind() {
        return "MONTHLY";
    }

    @Override
    protected Period period(LocalDate date) {
        return ReportPeriod.MONTH.around(date);
    }

    @Override
    protected List<Period> rows(Period period) {
        return ReportPeriod.MONTH.rows(period);
    }

    @Override
    protected String rowLabel(Period row) {
        return ReportText.range(row);
    }

    @Override
    protected String title(Period period) {
        return "Monthly report: " + ReportText.month(period.from());
    }

    @Override
    protected List<String> notes(ClientHistory history) {
        List<String> notes = new ArrayList<>();
        notes.add("You completed " + ReportText.count(history.workouts().size(), "workout") + " this month, "
                + ReportText.kg(history.volumeKg()) + " lifted in all.");
        if (history.weightChangeKg() != null) {
            notes.add("Your weight trend changed by " + ReportText.signedKg(history.weightChangeKg())
                    + " (7-day average, " + ReportText.kg(history.weightStartKg()) + " → "
                    + ReportText.kg(history.weightEndKg()) + ").");
        }
        rows(history.period()).stream()
                .map(history::within)
                .filter(week -> week.volumeKg().signum() > 0)
                .max(Comparator.comparing(ClientHistory::volumeKg))
                .ifPresent(best -> notes.add("Your strongest week was " + ReportText.range(best.period()) + ", with "
                        + ReportText.kg(best.volumeKg()) + " lifted."));
        return notes;
    }
}
