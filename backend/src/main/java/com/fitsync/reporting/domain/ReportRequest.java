package com.fitsync.reporting.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Who asks for a report about whom, and for which week or month.
 *
 * @param date any day of the week or month the report is about
 */
public record ReportRequest(UserId viewer, UserId client, LocalDate date) {

    public ReportRequest {
        Objects.requireNonNull(viewer, "viewer must not be null");
        Objects.requireNonNull(client, "client must not be null");
        Objects.requireNonNull(date, "date must not be null");
    }
}
