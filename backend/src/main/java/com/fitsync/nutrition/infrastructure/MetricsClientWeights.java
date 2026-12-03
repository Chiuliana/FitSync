package com.fitsync.nutrition.infrastructure;

import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.metrics.contracts.LatestBodyWeight;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.ClientWeights;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements Nutrition's {@link ClientWeights} port by asking Body Metrics' public {@link BodyWeights}
 * contract (FR-14). It hands on the 7-day average, not the last weigh-in: one salty day would otherwise move the
 * calorie target.
 */
@Component
class MetricsClientWeights implements ClientWeights {

    private final BodyWeights weights;

    MetricsClientWeights(BodyWeights weights) {
        this.weights = weights;
    }

    @Override
    public Optional<BigDecimal> currentKg(ClientId client) {
        return weights.latest(client.value()).map(LatestBodyWeight::average7dKg);
    }
}
