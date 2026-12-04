package com.fitsync.reporting.application;

/**
 * Query FR-28: a report as a file.
 *
 * @param format only {@code csv} in Phase 1 (PDF is Phase 2)
 */
public record ExportReportQuery(GetReportQuery report, String format) {
}
