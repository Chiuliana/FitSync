package com.fitsync.nutrition.application;

import java.time.LocalDate;
import java.util.UUID;

/** Query FR-10, FR-13: what the client ate and drank on one of their days. */
public record GetNutritionDayQuery(UUID clientId, LocalDate date) {
}
