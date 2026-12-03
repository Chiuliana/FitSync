package com.fitsync.metrics.contracts;

import java.util.Optional;
import java.util.UUID;

/**
 * What other modules may ask Body Metrics about a client's weight (FR-14, FR-15). Implemented inside Body Metrics;
 * a reader depends on this interface only, never on the module's classes.
 * <p>
 * First reader: the calorie target (FR-12, step 7), whose formulas need the weight. Nutrition asks through a port of
 * its own, implemented by an adapter in its {@code infrastructure} that calls this interface, so Nutrition's domain
 * never sees Body Metrics.
 */
public interface BodyWeights {

    /** The client's most recent weigh-in, or empty when they never weighed in. */
    Optional<LatestBodyWeight> latest(UUID clientId);
}
