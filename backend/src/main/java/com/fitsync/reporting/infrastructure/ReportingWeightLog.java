package com.fitsync.reporting.infrastructure;

import com.fitsync.metrics.contracts.BodyWeightHistory;
import com.fitsync.reporting.domain.Period;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.reporting.domain.WeighIn;
import com.fitsync.reporting.domain.WeightLog;
import java.util.List;
import org.springframework.stereotype.Component;

/** Implements {@link WeightLog} with Body Metrics' public {@code BodyWeightHistory} contract. */
@Component
class ReportingWeightLog implements WeightLog {

    private final BodyWeightHistory history;

    ReportingWeightLog(BodyWeightHistory history) {
        this.history = history;
    }

    @Override
    public List<WeighIn> weighInsIn(UserId client, Period period) {
        return history.between(client.value(), period.from(), period.to()).stream()
                .map(point -> new WeighIn(point.date(), point.kg(), point.average7dKg()))
                .toList();
    }
}
