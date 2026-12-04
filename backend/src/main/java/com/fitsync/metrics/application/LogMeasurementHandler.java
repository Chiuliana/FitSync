package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyMeasurement;
import com.fitsync.metrics.domain.BodyMeasurementRepository;
import com.fitsync.metrics.domain.BodyPart;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.WeighInDate;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumMap;

/** Logs or completes a day's body measurements (FR-14), with the same day rules as a weigh-in. */
public final class LogMeasurementHandler implements CommandHandler<LogMeasurementCommand, Result<MeasurementView>> {

    private final BodyMeasurementRepository measurements;
    private final Clock clock;

    public LogMeasurementHandler(BodyMeasurementRepository measurements, Clock clock) {
        this.measurements = measurements;
        this.clock = clock;
    }

    @Override
    public Class<LogMeasurementCommand> commandType() {
        return LogMeasurementCommand.class;
    }

    @Override
    public Result<MeasurementView> handle(LogMeasurementCommand command) {
        var owner = new ClientId(command.clientId());
        var given = new EnumMap<BodyPart, BigDecimal>(BodyPart.class);
        put(given, BodyPart.WAIST, command.waistCm());
        put(given, BodyPart.CHEST, command.chestCm());
        put(given, BodyPart.ARM, command.armCm());
        put(given, BodyPart.THIGH, command.thighCm());
        return WeighInDate.parse(command.date(), LocalDate.now(clock))
                .flatMap(date -> BodyMeasurement.parse(given).map(parts -> {
                    var day = measurements.findByOwnerAndDate(owner, date)
                            .orElseGet(() -> BodyMeasurement.on(owner, date));
                    day.record(parts);
                    measurements.save(day);
                    return MeasurementView.of(day);
                }));
    }

    private static void put(EnumMap<BodyPart, BigDecimal> parts, BodyPart part, BigDecimal cm) {
        if (cm != null) {
            parts.put(part, cm);
        }
    }
}
