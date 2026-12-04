package com.fitsync.metrics.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Use case FR-14: log body measurements for a day; the parts left {@code null} are not changed. */
public record LogMeasurementCommand(UUID clientId, LocalDate date, BigDecimal waistCm, BigDecimal chestCm,
                                    BigDecimal armCm, BigDecimal thighCm)
        implements Command<Result<MeasurementView>> {
}
