package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.BodyWeightLog;
import com.fitsync.coaching.domain.BodyWeightReading;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.metrics.contracts.BodyWeights;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implements {@link BodyWeightLog} with Body Metrics' public {@code BodyWeights} contract. */
@Component
class MetricsBodyWeightLog implements BodyWeightLog {

    private final BodyWeights bodyWeights;

    MetricsBodyWeightLog(BodyWeights bodyWeights) {
        this.bodyWeights = bodyWeights;
    }

    @Override
    public Optional<BodyWeightReading> latest(ClientId client) {
        return bodyWeights.latest(client.value())
                .map(latest -> new BodyWeightReading(latest.date(), latest.kg(), latest.average7dKg()));
    }
}
