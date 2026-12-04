package com.fitsync.metrics.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** GDPR (FR-30): a client's weigh-ins and body measurements. */
@Component
class MetricsPersonalData implements PersonalData {

    private final JdbcClient jdbc;

    MetricsPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return "metrics";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("weighIns", jdbc.sql("SELECT * FROM metrics.body_weight WHERE owner_id = ?").param(userId).query().listOfRows());
        data.put("measurements", jdbc.sql("SELECT * FROM metrics.body_measurement WHERE owner_id = ?").param(userId).query().listOfRows());
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM metrics.body_weight WHERE owner_id = ?").param(userId).update();
        jdbc.sql("DELETE FROM metrics.body_measurement WHERE owner_id = ?").param(userId).update();
    }
}
