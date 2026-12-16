package com.fitsync.nutrition.application;

import java.time.LocalDate;
import java.util.UUID;

/** Query FR-27: the client's days from {@code from} to {@code to}, both included, e.g. for a report. */
public record GetNutritionDaysQuery(UUID clientId, LocalDate from, LocalDate to) {
}
