package com.fitsync.reporting.application;

import com.fitsync.reporting.domain.Report;
import com.fitsync.reporting.domain.ReportRow;
import com.fitsync.reporting.domain.ReportSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** A report in plain types for the API (FR-27). */
public record ReportView(String kind, String title, UUID clientId, LocalDate from, LocalDate to, Summary summary,
                         List<Row> rows, List<String> notes) {

    public record Summary(int days, int workouts, int trainingDays, int workingSets, BigDecimal volumeKg,
                          int daysWithFood, int daysOnCalorieTarget, BigDecimal averageKcal, Integer averageWaterMl,
                          BigDecimal weightStartKg, BigDecimal weightEndKg, BigDecimal weightChangeKg) {

        static Summary of(ReportSummary s) {
            return new Summary(s.days(), s.workouts(), s.trainingDays(), s.workingSets(), s.volumeKg(),
                    s.daysWithFood(), s.daysOnCalorieTarget(), s.averageKcal(), s.averageWaterMl(),
                    s.weightStartKg(), s.weightEndKg(), s.weightChangeKg());
        }
    }

    public record Row(String label, LocalDate from, LocalDate to, int workouts, int workingSets, BigDecimal volumeKg,
                      BigDecimal averageKcal, Integer averageWaterMl, BigDecimal weightKg) {

        static Row of(ReportRow r) {
            return new Row(r.label(), r.period().from(), r.period().to(), r.workouts(), r.workingSets(),
                    r.volumeKg(), r.averageKcal(), r.averageWaterMl(), r.weightKg());
        }
    }

    static ReportView of(Report report) {
        return new ReportView(report.kind(), report.title(), report.client().value(), report.period().from(),
                report.period().to(), Summary.of(report.summary()), report.rows().stream().map(Row::of).toList(),
                report.notes());
    }
}
