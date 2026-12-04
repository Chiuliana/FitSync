package com.fitsync.reporting.domain;

import com.fitsync.sharedkernel.DomainError;

/** The ways a Reporting request can fail, each with a stable code for the API. */
public final class ReportingErrors {

    /** Also for a client the viewer may not see, so the answer never reveals who is coached by whom (NFR-02). */
    public static final DomainError CLIENT_NOT_FOUND =
            new DomainError("reporting.client.not-found", "No client with this id among yours");
    public static final DomainError CLIENT_REQUIRED =
            new DomainError("reporting.client.required", "A coach must say which client the report is about");
    public static final DomainError PERIOD_UNKNOWN =
            new DomainError("reporting.period.unknown", "The period must be WEEKLY or MONTHLY");
    public static final DomainError FORMAT_UNSUPPORTED =
            new DomainError("reporting.format.unsupported", "Only the csv format is available (PDF comes later)");

    private ReportingErrors() {
    }
}
