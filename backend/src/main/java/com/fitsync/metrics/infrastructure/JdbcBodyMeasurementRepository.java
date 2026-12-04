package com.fitsync.metrics.infrastructure;

import com.fitsync.metrics.domain.BodyMeasurement;
import com.fitsync.metrics.domain.BodyMeasurementRepository;
import com.fitsync.metrics.domain.BodyPart;
import com.fitsync.metrics.domain.ClientId;
import com.fitsync.metrics.domain.WeighInDate;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Adapter: one row per client and day in {@code metrics.body_measurement}, a column per part. */
@Component
class JdbcBodyMeasurementRepository implements BodyMeasurementRepository {

    private static final String COLUMNS = "owner_id, measured_on, waist_cm, chest_cm, arm_cm, thigh_cm";

    private final JdbcClient jdbc;

    JdbcBodyMeasurementRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<BodyMeasurement> findByOwnerAndDate(ClientId owner, WeighInDate date) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM metrics.body_measurement WHERE owner_id = ? AND measured_on = ?")
                .params(owner.value(), date.value())
                .query((row, number) -> toDomain(row))
                .optional();
    }

    @Override
    public List<BodyMeasurement> findByOwnerSince(ClientId owner, WeighInDate from) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM metrics.body_measurement WHERE owner_id = ? AND measured_on >= ?"
                        + " ORDER BY measured_on DESC")
                .params(owner.value(), from.value())
                .query((row, number) -> toDomain(row))
                .list();
    }

    @Override
    public void save(BodyMeasurement measurement) {
        var cm = measurement.centimetres();
        jdbc.sql("""
                        INSERT INTO metrics.body_measurement (owner_id, measured_on, waist_cm, chest_cm, arm_cm, thigh_cm)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON CONFLICT (owner_id, measured_on) DO UPDATE SET waist_cm = EXCLUDED.waist_cm,
                            chest_cm = EXCLUDED.chest_cm, arm_cm = EXCLUDED.arm_cm, thigh_cm = EXCLUDED.thigh_cm""")
                .params(measurement.owner().value(), measurement.date().value(), cm.get(BodyPart.WAIST),
                        cm.get(BodyPart.CHEST), cm.get(BodyPart.ARM), cm.get(BodyPart.THIGH))
                .update();
    }

    private static BodyMeasurement toDomain(ResultSet row) throws SQLException {
        var parts = new EnumMap<BodyPart, BigDecimal>(BodyPart.class);
        put(parts, BodyPart.WAIST, row.getBigDecimal("waist_cm"));
        put(parts, BodyPart.CHEST, row.getBigDecimal("chest_cm"));
        put(parts, BodyPart.ARM, row.getBigDecimal("arm_cm"));
        put(parts, BodyPart.THIGH, row.getBigDecimal("thigh_cm"));
        return BodyMeasurement.reconstitute(new ClientId(row.getObject("owner_id", java.util.UUID.class)),
                new WeighInDate(row.getDate("measured_on").toLocalDate()), parts);
    }

    private static void put(EnumMap<BodyPart, BigDecimal> parts, BodyPart part, BigDecimal cm) {
        if (cm != null) {
            parts.put(part, cm);
        }
    }
}
