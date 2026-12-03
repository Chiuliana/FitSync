package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyWeight;
import com.fitsync.metrics.domain.BodyWeightId;
import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.Kilograms;
import com.fitsync.metrics.domain.MovingAverage;
import com.fitsync.metrics.domain.WeighInDate;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Logs a client's weight for a day (FR-14), or corrects it when the day already has a weigh-in, then hands
 * {@code BodyWeightLogged} to the event dispatcher (Observer, pattern 11). Answers with the new 7-day average (FR-15).
 */
public final class LogBodyWeightHandler implements CommandHandler<LogBodyWeightCommand, Result<BodyWeightView>> {

    private final BodyWeightRepository weights;
    private final DomainEventDispatcher events;
    private final Clock clock;

    public LogBodyWeightHandler(BodyWeightRepository weights, DomainEventDispatcher events, Clock clock) {
        this.weights = weights;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public Class<LogBodyWeightCommand> commandType() {
        return LogBodyWeightCommand.class;
    }

    @Override
    public Result<BodyWeightView> handle(LogBodyWeightCommand command) {
        var owner = new ClientId(command.clientId());
        return WeighInDate.parse(command.date(), LocalDate.now(clock))
                .flatMap(date -> Kilograms.parse(command.kg()).map(kg -> {
                    var weighIn = weights.findByOwnerAndDate(owner, date)
                            .map(existing -> {
                                existing.correct(kg, clock.instant());
                                return existing;
                            })
                            .orElseGet(() -> BodyWeight.log(BodyWeightId.newId(), owner, date, kg, clock.instant()));
                    weights.save(weighIn);
                    events.dispatchAll(weighIn.pullDomainEvents());
                    return BodyWeightView.of(weighIn, averageOn(owner, date));
                }));
    }

    private BigDecimal averageOn(ClientId owner, WeighInDate date) {
        var window = weights.findByOwnerBetween(owner,
                new WeighInDate(date.value().minusDays(MovingAverage.DAYS - 1L)), date);
        return new MovingAverage(window).on(date.value()).orElseThrow();
    }
}
