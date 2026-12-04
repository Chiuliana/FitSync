package com.fitsync.reporting.domain;

import java.util.List;
import java.util.Objects;

/**
 * A finished report (FR-27): the same parts for every kind, filled in differently by each {@link ReportGenerator}.
 *
 * @param kind  WEEKLY, MONTHLY or COACH_CLIENT
 * @param notes short sentences that explain the numbers; which ones depends on the kind of report
 */
public record Report(String kind, String title, UserId client, Period period, ReportSummary summary,
                     List<ReportRow> rows, List<String> notes) {

    public Report {
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(client, "client must not be null");
        Objects.requireNonNull(period, "period must not be null");
        Objects.requireNonNull(summary, "summary must not be null");
        rows = List.copyOf(rows);
        notes = List.copyOf(notes);
    }
}
