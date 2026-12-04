package com.fitsync.metrics.infrastructure;

import com.fitsync.metrics.application.BodyWeightHistoryView;
import com.fitsync.metrics.application.GetBodyWeightHistoryHandler;
import com.fitsync.metrics.application.GetBodyWeightHistoryQuery;
import com.fitsync.metrics.contracts.BodyWeightHistory;
import com.fitsync.metrics.contracts.BodyWeightPoint;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements the public {@link BodyWeightHistory} contract with the module's weight-chart use case (FR-15). */
@Component
class BodyWeightHistoryAdapter implements BodyWeightHistory {

    private final GetBodyWeightHistoryHandler history;

    BodyWeightHistoryAdapter(GetBodyWeightHistoryHandler history) {
        this.history = history;
    }

    @Override
    public List<BodyWeightPoint> between(UUID clientId, LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        var chart = switch (history.handle(new GetBodyWeightHistoryQuery(clientId, from, to))) {
            case Result.Success<BodyWeightHistoryView>(BodyWeightHistoryView view) -> view;
            case Result.Failure<BodyWeightHistoryView>(DomainError error) ->
                    throw new IllegalArgumentException(error.message());
        };
        return chart.days().stream()
                .filter(day -> day.kg() != null)                                 // only the days with a weigh-in
                .map(day -> new BodyWeightPoint(day.date(), day.kg(), day.average7dKg()))
                .toList();
    }
}
