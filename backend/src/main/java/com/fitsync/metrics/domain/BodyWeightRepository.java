package com.fitsync.metrics.domain;

import java.util.List;
import java.util.Optional;

/** Port: where weigh-ins are kept (FR-14). */
public interface BodyWeightRepository {

    Optional<BodyWeight> findByOwnerAndDate(ClientId owner, WeighInDate date);

    /** The client's weigh-ins from {@code from} to {@code to}, both included, oldest first. */
    List<BodyWeight> findByOwnerBetween(ClientId owner, WeighInDate from, WeighInDate to);

    /** The client's most recent weigh-in. */
    Optional<BodyWeight> findLatest(ClientId owner);

    /** Inserts a new weigh-in or stores a corrected one. */
    void save(BodyWeight weighIn);
}
