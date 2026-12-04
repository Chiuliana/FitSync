package com.fitsync.metrics.domain;

import java.util.List;
import java.util.Optional;

/** Port: where clients' body measurements are kept. */
public interface BodyMeasurementRepository {

    Optional<BodyMeasurement> findByOwnerAndDate(ClientId owner, WeighInDate date);

    /** The days from {@code from} on, the newest first. */
    List<BodyMeasurement> findByOwnerSince(ClientId owner, WeighInDate from);

    void save(BodyMeasurement measurement);
}
