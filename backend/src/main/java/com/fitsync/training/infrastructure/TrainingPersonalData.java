package com.fitsync.training.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** GDPR (FR-30): a client's workouts with their sets, records and progression suggestions. */
@Component
class TrainingPersonalData implements PersonalData {

    private final JdbcClient jdbc;

    TrainingPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return "training";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("workouts", rows("SELECT * FROM training.workout_session WHERE client_id = ? ORDER BY started_at", userId));
        data.put("sets", rows("""
                SELECT e.session_id, x.name AS exercise, s.* FROM training.set_entry s
                JOIN training.session_exercise e ON e.id = s.session_exercise_id
                JOIN training.workout_session w ON w.id = e.session_id
                JOIN training.exercise x ON x.id = e.exercise_id
                WHERE w.client_id = ?""", userId));
        data.put("personalRecords", rows("SELECT * FROM training.personal_record WHERE client_id = ?", userId));
        data.put("suggestions", rows("SELECT * FROM training.progression_suggestion WHERE client_id = ?", userId));
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM training.personal_record WHERE client_id = ?").param(userId).update();
        jdbc.sql("DELETE FROM training.progression_suggestion WHERE client_id = ?").param(userId).update();
        // sessions take their exercises, sets and undo history with them (ON DELETE CASCADE)
        jdbc.sql("DELETE FROM training.workout_session WHERE client_id = ?").param(userId).update();
    }

    private List<Map<String, Object>> rows(String sql, UUID userId) {
        return jdbc.sql(sql).param(userId).query().listOfRows();
    }
}
