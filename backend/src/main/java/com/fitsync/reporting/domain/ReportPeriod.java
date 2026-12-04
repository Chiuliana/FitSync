package com.fitsync.reporting.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** How long a report looks back (FR-27): a calendar week, Monday to Sunday, or a calendar month. */
public enum ReportPeriod {

    WEEK {
        @Override
        public Period around(LocalDate date) {
            var monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return new Period(monday, monday.plusDays(6));
        }

        /** One row per day. */
        @Override
        public List<Period> rows(Period period) {
            return period.days().stream().map(Period::day).toList();
        }
    },

    MONTH {
        @Override
        public Period around(LocalDate date) {
            return new Period(date.withDayOfMonth(1), date.with(TemporalAdjusters.lastDayOfMonth()));
        }

        /** One row per calendar week, cut at the month's edges: the first and last may be shorter. */
        @Override
        public List<Period> rows(Period period) {
            List<Period> weeks = new ArrayList<>();
            var start = period.from();
            while (!start.isAfter(period.to())) {
                var sunday = start.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
                var end = sunday.isAfter(period.to()) ? period.to() : sunday;
                weeks.add(new Period(start, end));
                start = end.plusDays(1);
            }
            return List.copyOf(weeks);
        }
    };

    /** The week or month that contains {@code date}. */
    public abstract Period around(LocalDate date);

    /** How the period is split into the report's rows. */
    public abstract List<Period> rows(Period period);
}
