package com.fitsync.nutrition.domain;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Port: the client's body weight (FR-14), which the calorie and water targets need (FR-12, FR-13). Implemented in
 * Nutrition's {@code infrastructure} by an adapter that asks {@code metrics.contracts.BodyWeights}.
 */
public interface ClientWeights {

    /**
     * The weight to work with: the 7-day average ending on the latest weigh-in, steadier than one weigh-in (which can
     * be a kilogram off because of water and salt), or empty when the client never weighed in.
     */
    Optional<BigDecimal> currentKg(ClientId client);
}
