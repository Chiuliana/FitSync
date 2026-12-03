package com.fitsync.metrics.infrastructure;

import com.fitsync.metrics.application.GetLatestBodyWeightHandler;
import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.metrics.contracts.LatestBodyWeight;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implements the module's public {@link BodyWeights} contract by asking its own use case, and translates the answer
 * into the contract's plain record. The contract never changes because of an internal change, and the reverse.
 */
@Component
class BodyWeightsAdapter implements BodyWeights {

    private final GetLatestBodyWeightHandler latest;

    BodyWeightsAdapter(GetLatestBodyWeightHandler latest) {
        this.latest = latest;
    }

    @Override
    public Optional<LatestBodyWeight> latest(UUID clientId) {
        return latest.handle(clientId)
                .map(view -> new LatestBodyWeight(clientId, view.date(), view.kg(), view.average7dKg()));
    }
}
