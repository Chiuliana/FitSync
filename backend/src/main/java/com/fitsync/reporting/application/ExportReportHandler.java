package com.fitsync.reporting.application;

import com.fitsync.reporting.domain.ReportingErrors;
import com.fitsync.sharedkernel.Result;
import java.util.Locale;

/**
 * FR-28: a report as a CSV file. It asks {@link GetReportHandler} for the same report the API shows, so the file and
 * the screen always agree, and only changes how it is written. PDF (future work) would be one more format here.
 */
public final class ExportReportHandler {

    private final GetReportHandler reports;

    public ExportReportHandler(GetReportHandler reports) {
        this.reports = reports;
    }

    public Result<ExportedFile> handle(ExportReportQuery query) {
        if (query.format() == null || !query.format().trim().equalsIgnoreCase("csv")) {
            return Result.failure(ReportingErrors.FORMAT_UNSUPPORTED);
        }
        return reports.handle(query.report()).map(report -> new ExportedFile(
                "fitsync-" + report.kind().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + report.from() + ".csv",
                "text/csv", ReportCsv.write(report)));
    }
}
