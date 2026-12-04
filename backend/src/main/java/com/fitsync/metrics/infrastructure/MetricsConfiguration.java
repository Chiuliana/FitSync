package com.fitsync.metrics.infrastructure;

import com.fitsync.metrics.application.GetBodyWeightHistoryHandler;
import com.fitsync.metrics.application.GetLatestBodyWeightHandler;
import com.fitsync.metrics.application.LogBodyWeightHandler;
import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import java.time.Clock;
import com.fitsync.metrics.application.GetMeasurementsHandler;
import com.fitsync.metrics.application.LogMeasurementHandler;
import com.fitsync.metrics.domain.BodyMeasurementRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the Body Metrics use cases into Spring. The handlers carry no Spring annotations, so they are declared here
 * with the adapters that implement their ports.
 */
@Configuration(proxyBeanMethods = false)
class MetricsConfiguration {

    @Bean
    LogBodyWeightHandler logBodyWeightHandler(BodyWeightRepository weights, DomainEventDispatcher events,
                                              Clock clock) {
        return new LogBodyWeightHandler(weights, events, clock);
    }

    @Bean
    GetBodyWeightHistoryHandler getBodyWeightHistoryHandler(BodyWeightRepository weights, Clock clock) {
        return new GetBodyWeightHistoryHandler(weights, clock);
    }

    @Bean
    LogMeasurementHandler logMeasurementHandler(BodyMeasurementRepository measurements, Clock clock) {
        return new LogMeasurementHandler(measurements, clock);
    }

    @Bean
    GetMeasurementsHandler getMeasurementsHandler(BodyMeasurementRepository measurements, Clock clock) {
        return new GetMeasurementsHandler(measurements, clock);
    }

    @Bean
    GetLatestBodyWeightHandler getLatestBodyWeightHandler(BodyWeightRepository weights) {
        return new GetLatestBodyWeightHandler(weights);
    }
}
