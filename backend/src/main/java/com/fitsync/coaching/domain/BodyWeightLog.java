package com.fitsync.coaching.domain;

import java.util.Optional;

/** A client's body weight, read from Body Metrics (FR-18). */
public interface BodyWeightLog {

    /** The latest weigh-in; empty when the client never weighed in. */
    Optional<BodyWeightReading> latest(ClientId client);
}
