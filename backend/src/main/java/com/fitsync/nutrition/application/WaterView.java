package com.fitsync.nutrition.application;

import com.fitsync.nutrition.domain.WaterEntry;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A water entry in plain types for the web layer (FR-13). */
public record WaterView(UUID id, LocalDate date, int ml, Instant loggedAt) {

    static WaterView of(WaterEntry entry) {
        return new WaterView(entry.id().value(), entry.date().value(), entry.ml(), entry.loggedAt());
    }
}
