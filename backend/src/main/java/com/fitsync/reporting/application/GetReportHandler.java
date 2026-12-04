package com.fitsync.reporting.application;

import com.fitsync.reporting.domain.ReportGenerator;
import com.fitsync.reporting.domain.ReportPeriod;
import com.fitsync.reporting.domain.ReportRequest;
import com.fitsync.reporting.domain.ReportingErrors;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * FR-27: picks the report generator for the viewer and the period, and runs its template method. A client gets their
 * own weekly or monthly report; a coach gets the per-client report about the client they name. Which data, which rows
 * and who may see it is each generator's business.
 */
public final class GetReportHandler {

    private final Map<ReportPeriod, ReportGenerator> clientReports;
    private final Map<ReportPeriod, ReportGenerator> coachReports;
    private final Clock clock;

    /**
     * @param clientReports the client's own reports, by period ({@code WeeklyReport}, {@code MonthlyReport})
     * @param coachReports  the coach's per-client reports, by period ({@code CoachClientReport})
     */
    public GetReportHandler(Map<ReportPeriod, ReportGenerator> clientReports,
                            Map<ReportPeriod, ReportGenerator> coachReports, Clock clock) {
        this.clientReports = Map.copyOf(clientReports);
        this.coachReports = Map.copyOf(coachReports);
        this.clock = clock;
    }

    public Result<ReportView> handle(GetReportQuery query) {
        var period = parse(query.period());
        if (period.isEmpty()) {
            return Result.failure(ReportingErrors.PERIOD_UNKNOWN);
        }
        if (query.viewerIsCoach() && query.clientId() == null) {
            return Result.failure(ReportingErrors.CLIENT_REQUIRED);
        }
        var generator = (query.viewerIsCoach() ? coachReports : clientReports).get(period.get());
        var viewer = new UserId(query.viewerId());
        var client = query.clientId() != null ? new UserId(query.clientId()) : viewer;
        var date = query.date() != null ? query.date() : LocalDate.now(clock);
        return generator.generate(new ReportRequest(viewer, client, date)).map(ReportView::of);
    }

    /** "weekly" → WEEK, "monthly" → MONTH. */
    private static Optional<ReportPeriod> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "WEEKLY" -> Optional.of(ReportPeriod.WEEK);
            case "MONTHLY" -> Optional.of(ReportPeriod.MONTH);
            default -> Optional.empty();
        };
    }
}
