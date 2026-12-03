package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.MovingAverage;
import com.fitsync.metrics.domain.WeighInDate;
import java.util.Optional;
import java.util.UUID;

/**
 * A client's most recent weigh-in and the 7-day average ending on its day (FR-14, FR-15). Other modules reach it
 * through {@code metrics.contracts.BodyWeights}: the calorie target (FR-12, step 7) needs the client's weight.
 */
public final class GetLatestBodyWeightHandler {

    private final BodyWeightRepository weights;

    public GetLatestBodyWeightHandler(BodyWeightRepository weights) {
        this.weights = weights;
    }

    public Optional<BodyWeightView> handle(UUID clientId) {
        var owner = new ClientId(clientId);
        return weights.findLatest(owner).map(latest -> {
            var date = latest.date();
            var window = weights.findByOwnerBetween(owner,
                    new WeighInDate(date.value().minusDays(MovingAverage.DAYS - 1L)), date);
            return BodyWeightView.of(latest, new MovingAverage(window).on(date.value()).orElseThrow());
        });
    }
}
