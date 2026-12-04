package com.fitsync.reporting.application;

/**
 * Query FR-28: a report as a file.
 *
 * @param format only {@code csv} (PDF is future work)
 */
public record ExportReportQuery(GetReportQuery report, String format) {
}
