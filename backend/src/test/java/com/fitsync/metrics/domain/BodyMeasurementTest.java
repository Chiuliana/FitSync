package com.fitsync.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-14: which measurements are accepted, and that measuring again keeps the parts not given. */
class BodyMeasurementTest {

    @Test
    void acceptsTenToThreeHundredCentimetresRoundedToAMillimetre() {
        assertThat(BodyMeasurement.parse(Map.of(BodyPart.WAIST, new BigDecimal("82.54"))))
                .isEqualTo(Result.success(Map.of(BodyPart.WAIST, new BigDecimal("82.5"))));
        assertThat(BodyMeasurement.parse(Map.of(BodyPart.ARM, new BigDecimal("9.9"))))
                .isEqualTo(Result.failure(MetricsErrors.MEASUREMENT_INVALID));
        assertThat(BodyMeasurement.parse(Map.of(BodyPart.CHEST, new BigDecimal("300.1"))))
                .isEqualTo(Result.failure(MetricsErrors.MEASUREMENT_INVALID));
        var nothing = new HashMap<BodyPart, BigDecimal>();
        nothing.put(BodyPart.THIGH, null);
        assertThat(BodyMeasurement.parse(nothing)).isEqualTo(Result.failure(MetricsErrors.MEASUREMENT_EMPTY));
    }

    @Test
    void recordingAgainChangesOnlyTheGivenParts() {
        var day = BodyMeasurement.on(new ClientId(UUID.randomUUID()), new WeighInDate(LocalDate.of(2026, 12, 4)));
        day.record(Map.of(BodyPart.WAIST, new BigDecimal("82.5"), BodyPart.ARM, new BigDecimal("33.0")));
        day.record(Map.of(BodyPart.ARM, new BigDecimal("33.5")));

        assertThat(day.centimetres()).containsOnly(Map.entry(BodyPart.WAIST, new BigDecimal("82.5")),
                Map.entry(BodyPart.ARM, new BigDecimal("33.5")));
    }
}
