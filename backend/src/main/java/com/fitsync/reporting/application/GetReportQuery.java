package com.fitsync.reporting.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Query FR-27: a weekly or monthly report.
 *
 * @param viewerIsCoach a coach gets the per-client report and must name the client
 * @param clientId      whose report; a client may leave it out (their own)
 * @param period        WEEKLY or MONTHLY, as the API spells it
 * @param date          any day of the week or month; today when {@code null}
 */
public record GetReportQuery(UUID viewerId, boolean viewerIsCoach, UUID clientId, String period, LocalDate date) {
}
