package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyWeight;
import com.fitsync.metrics.domain.BodyWeightRepository;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.MetricsErrors;
import com.fitsync.metrics.domain.MovingAverage;
import com.fitsync.metrics.domain.WeighInDate;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A client's weight chart: each day's weigh-in and 7-day average (FR-15). The six days before {@code from} are read
 * too, so the first point's average is a full week's, like every other point's.
 */
public final class GetBodyWeightHistoryHandler {

    static final int DEFAULT_DAYS = 30;

    private final BodyWeightRepository weights;
    private final Clock clock;

    public GetBodyWeightHistoryHandler(BodyWeightRepository weights, Clock clock) {
        this.weights = weights;
        this.clock = clock;
    }

    public Result<BodyWeightHistoryView> handle(GetBodyWeightHistoryQuery query) {
        var to = Optional.ofNullable(query.to()).orElseGet(() -> LocalDate.now(clock));
        var from = Optional.ofNullable(query.from()).orElseGet(() -> to.minusDays(DEFAULT_DAYS - 1L));
        if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) + 1 > MetricsErrors.MAX_RANGE_DAYS) {
            return Result.failure(MetricsErrors.RANGE_INVALID);
        }
        var weighIns = weights.findByOwnerBetween(new ClientId(query.clientId()),
                new WeighInDate(from.minusDays(MovingAverage.DAYS - 1L)), new WeighInDate(to));
        var average = new MovingAverage(weighIns);
        Map<LocalDate, BodyWeight> byDay = weighIns.stream()
                .collect(Collectors.toMap(weighIn -> weighIn.date().value(), Function.identity()));

        var days = from.datesUntil(to.plusDays(1))
                .map(day -> new BodyWeightHistoryView.DayView(day,
                        Optional.ofNullable(byDay.get(day)).map(weighIn -> weighIn.weight().value()).orElse(null),
                        average.on(day).orElse(null)))
                .toList();
        return Result.success(new BodyWeightHistoryView(from, to, days));
    }
}
