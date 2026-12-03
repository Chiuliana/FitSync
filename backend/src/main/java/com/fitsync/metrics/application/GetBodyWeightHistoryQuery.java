package com.fitsync.metrics.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Query FR-15: a client's weight from {@code from} to {@code to}, for the progress chart. Either may be left out:
 * {@code to} is then the server's today and {@code from} the 30 days ending on {@code to}.
 */
public record GetBodyWeightHistoryQuery(UUID clientId, LocalDate from, LocalDate to) {
}
