package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * A client's body measurements on one day (FR-14): waist, chest, arm and thigh, in centimetres, each optional. One per
 * client and day; measuring again the same day changes only the parts given, so the client can add their arm later.
 */
public final class BodyMeasurement {

    public static final BigDecimal MIN_CM = new BigDecimal("10");
    public static final BigDecimal MAX_CM = new BigDecimal("300");

    private final ClientId owner;
    private final WeighInDate date;
    private final EnumMap<BodyPart, BigDecimal> centimetres;

    private BodyMeasurement(ClientId owner, WeighInDate date, Map<BodyPart, BigDecimal> centimetres) {
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.centimetres = new EnumMap<>(BodyPart.class);
        this.centimetres.putAll(centimetres);
    }

    /** An empty day, before {@link #record} adds the parts. */
    public static BodyMeasurement on(ClientId owner, WeighInDate date) {
        return new BodyMeasurement(owner, date, Map.of());
    }

    public static BodyMeasurement reconstitute(ClientId owner, WeighInDate date, Map<BodyPart, BigDecimal> centimetres) {
        return new BodyMeasurement(owner, date, centimetres);
    }

    /**
     * Checks the given parts: at least one, each 10–300 cm, rounded to 0.1 cm. Nothing changes until
     * {@link #record} is called with the result.
     */
    public static Result<Map<BodyPart, BigDecimal>> parse(Map<BodyPart, BigDecimal> given) {
        var parts = new EnumMap<BodyPart, BigDecimal>(BodyPart.class);
        given.forEach((part, cm) -> {
            if (cm != null) {
                parts.put(part, cm);
            }
        });
        if (parts.isEmpty()) {
            return Result.failure(MetricsErrors.MEASUREMENT_EMPTY);
        }
        for (var entry : parts.entrySet()) {
            var cm = entry.getValue();
            if (cm.compareTo(MIN_CM) < 0 || cm.compareTo(MAX_CM) > 0) {
                return Result.failure(MetricsErrors.MEASUREMENT_INVALID);
            }
            entry.setValue(cm.setScale(1, RoundingMode.HALF_UP));
        }
        return Result.success(parts);
    }

    /** Sets the given parts; the others keep their value. */
    public void record(Map<BodyPart, BigDecimal> parts) {
        centimetres.putAll(parts);
    }

    public ClientId owner() {
        return owner;
    }

    public WeighInDate date() {
        return date;
    }

    public Map<BodyPart, BigDecimal> centimetres() {
        return Map.copyOf(centimetres);
    }
}
