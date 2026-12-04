package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyMeasurementRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.WeighInDate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** A client's measurements of the last {@code days} days (FR-14), the newest first. */
public final class GetMeasurementsHandler {

    public static final int MAX_DAYS = 365;

    private final BodyMeasurementRepository measurements;
    private final Clock clock;

    public GetMeasurementsHandler(BodyMeasurementRepository measurements, Clock clock) {
        this.measurements = measurements;
        this.clock = clock;
    }

    public List<MeasurementView> handle(UUID clientId, int days) {
        var from = LocalDate.now(clock).minusDays(Math.clamp(days, 1, MAX_DAYS));
        return measurements.findByOwnerSince(new ClientId(clientId), new WeighInDate(from)).stream()
                .map(MeasurementView::of)
                .toList();
    }
}
