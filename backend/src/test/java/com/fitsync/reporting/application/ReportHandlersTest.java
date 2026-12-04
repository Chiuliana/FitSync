package com.fitsync.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.reporting.domain.CoachClientReport;
import com.fitsync.reporting.domain.MonthlyReport;
import com.fitsync.reporting.domain.ReportPeriod;
import com.fitsync.reporting.domain.ReportingErrors;
import com.fitsync.reporting.domain.ReportingFakes;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.reporting.domain.WeeklyReport;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-27, FR-28: the right report for the viewer and the period, and the same report as a CSV file. */
class ReportHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID MARIA = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-23T18:00:00Z"), ZoneOffset.UTC);

    private final ReportingFakes modules = new ReportingFakes();
    private final GetReportHandler reports = new GetReportHandler(
            Map.of(ReportPeriod.WEEK, new WeeklyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog),
                    ReportPeriod.MONTH, new MonthlyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog)),
            Map.of(ReportPeriod.WEEK, new CoachClientReport(ReportPeriod.WEEK, modules.coachRelation,
                            modules.workoutLog, modules.weightLog, modules.nutritionLog),
                    ReportPeriod.MONTH, new CoachClientReport(ReportPeriod.MONTH, modules.coachRelation,
                            modules.workoutLog, modules.weightLog, modules.nutritionLog)),
            CLOCK);
    private final ExportReportHandler export = new ExportReportHandler(reports);

    @BeforeEach
    void data() {
        modules.coachedBy.add(new UserId(MARIA));
        modules.workout("2026-12-21", 10, "2000.50");
        modules.food("2026-12-21", 3, "2100", 1500);
    }

    @Test
    void aClientGetsTheirOwnReportForTheWeekOfToday() {
        var report = reports.handle(new GetReportQuery(ANA, false, null, "weekly", null)).orElseThrow();

        assertThat(report.kind()).isEqualTo("WEEKLY");
        assertThat(report.clientId()).isEqualTo(ANA);
        assertThat(report.from()).isEqualTo(LocalDate.parse("2026-12-21"));
        assertThat(report.rows()).hasSize(7);
        assertThat(reports.handle(new GetReportQuery(ANA, false, ANA, "Monthly", LocalDate.parse("2026-11-05")))
                .orElseThrow().title()).isEqualTo("Monthly report: November 2026");
    }

    @Test
    void aCoachNamesTheClientAndGetsTheCoachReport() {
        assertThat(reports.handle(new GetReportQuery(MARIA, true, null, "weekly", null)))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_REQUIRED));

        var report = reports.handle(new GetReportQuery(MARIA, true, ANA, "monthly", null)).orElseThrow();

        assertThat(report.kind()).isEqualTo("COACH_CLIENT");
        assertThat(report.rows()).hasSize(5);
    }

    @Test
    void nobodyElseSeesTheReportAndTheIdIsNotRevealed() {
        var stranger = UUID.randomUUID();

        assertThat(reports.handle(new GetReportQuery(stranger, false, ANA, "weekly", null)))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        assertThat(reports.handle(new GetReportQuery(stranger, true, ANA, "weekly", null)))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        assertThat(reports.handle(new GetReportQuery(ANA, false, null, "yearly", null)))
                .isEqualTo(Result.failure(ReportingErrors.PERIOD_UNKNOWN));
        assertThat(reports.handle(new GetReportQuery(ANA, false, null, null, null)))
                .isEqualTo(Result.failure(ReportingErrors.PERIOD_UNKNOWN));
    }

    @Test
    void theExportIsTheSameReportAsCsv() {
        var file = export.handle(new ExportReportQuery(new GetReportQuery(ANA, false, null, "weekly", null), "CSV"))
                .orElseThrow();

        assertThat(file.fileName()).isEqualTo("fitsync-weekly-2026-12-21.csv");
        assertThat(file.contentType()).isEqualTo("text/csv");
        assertThat(file.content().split("\r\n")).hasSize(9)                        // header, 7 days, total
                .startsWith(ReportCsv.HEADER, "Mon 21 Dec,2026-12-21,2026-12-21,1,10,2000.5,2100,1500,",
                        "Tue 22 Dec,2026-12-22,2026-12-22,0,0,0,,,")
                .endsWith("TOTAL,2026-12-21,2026-12-27,1,10,2000.5,2100,1500,");
        assertThat(file.content()).endsWith("\r\n");
    }

    @Test
    void onlyCsvIsAvailableAndTheReportsRulesStillApply() {
        assertThat(export.handle(new ExportReportQuery(new GetReportQuery(ANA, false, null, "weekly", null), "pdf")))
                .isEqualTo(Result.failure(ReportingErrors.FORMAT_UNSUPPORTED));
        assertThat(export.handle(new ExportReportQuery(new GetReportQuery(ANA, false, null, "weekly", null), null)))
                .isEqualTo(Result.failure(ReportingErrors.FORMAT_UNSUPPORTED));
        assertThat(export.handle(new ExportReportQuery(
                new GetReportQuery(UUID.randomUUID(), true, ANA, "monthly", null), "csv")))
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        assertThat(export.handle(new ExportReportQuery(new GetReportQuery(MARIA, true, ANA, "monthly", null), "csv"))
                .orElseThrow().fileName()).isEqualTo("fitsync-coach-client-2026-12-01.csv");
    }

    @Test
    void csvCellsAreQuotedOnlyWhenNeeded() {
        assertThat(ReportCsv.cell(null)).isEmpty();
        assertThat(ReportCsv.cell("Mon 21 Dec")).isEqualTo("Mon 21 Dec");
        assertThat(ReportCsv.cell("a, b")).isEqualTo("\"a, b\"");
        assertThat(ReportCsv.cell("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(ReportCsv.cell(new java.math.BigDecimal("80.500"))).isEqualTo("80.5");
    }
}
