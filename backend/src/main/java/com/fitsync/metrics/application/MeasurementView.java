package com.fitsync.metrics.application;

import com.fitsync.metrics.domain.BodyMeasurement;
import com.fitsync.metrics.domain.BodyPart;
import java.math.BigDecimal;
import java.time.LocalDate;

/** One day's measurements in centimetres (FR-14); a part not measured that day is {@code null}. */
public record MeasurementView(LocalDate date, BigDecimal waistCm, BigDecimal chestCm, BigDecimal armCm,
                              BigDecimal thighCm) {

    static MeasurementView of(BodyMeasurement measurement) {
        var cm = measurement.centimetres();
        return new MeasurementView(measurement.date().value(), cm.get(BodyPart.WAIST), cm.get(BodyPart.CHEST),
                cm.get(BodyPart.ARM), cm.get(BodyPart.THIGH));
    }
}
