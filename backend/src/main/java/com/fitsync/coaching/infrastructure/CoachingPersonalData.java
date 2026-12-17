package com.fitsync.coaching.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * GDPR (FR-30): coach links, assigned plans, plan templates and session comments, on either side. A client's plan
 * copies go with their assignments. When a coach goes, so do their templates, but a plan they assigned is its client's
 * own copy (Prototype) and stays, as when the coaching ends: it only forgets its origin and who assigned it.
 */
@Component
class CoachingPersonalData implements PersonalData {

    /** Stands for a coach who deleted their account; no account has this id. */
    private static final UUID DELETED_COACH = new UUID(0, 0);

    private final JdbcClient jdbc;

    CoachingPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return "coaching";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("coachLinks", both("SELECT * FROM coaching.coach_client WHERE coach_id = ? OR client_id = ?", userId));
        data.put("planAssignments", both("SELECT * FROM coaching.plan_assignment WHERE coach_id = ? OR client_id = ?", userId));
        data.put("planTemplates", jdbc.sql("SELECT * FROM coaching.plan_template WHERE owner_id = ?").param(userId)
                .query().listOfRows());
        data.put("sessionComments", both("SELECT * FROM coaching.session_comment WHERE coach_id = ? OR client_id = ?", userId));
        return data;
    }

    @Override
    public void erase(UUID userId) {
        update("DELETE FROM coaching.session_comment WHERE coach_id = ? OR client_id = ?", userId, userId);
        update("DELETE FROM coaching.coach_client WHERE coach_id = ? OR client_id = ?", userId, userId);
        var copies = jdbc.sql("SELECT template_copy_id FROM coaching.plan_assignment WHERE client_id = ?")
                .param(userId).query(UUID.class).list();
        update("DELETE FROM coaching.plan_assignment WHERE client_id = ?", userId);
        for (var copy : copies) {
            update("UPDATE coaching.plan_template SET copied_from = NULL WHERE copied_from = ?", copy);
            update("DELETE FROM coaching.plan_template WHERE id = ?", copy);            // weeks and days cascade
        }
        update("""
                UPDATE coaching.plan_template SET owner_id = ?
                WHERE id IN (SELECT template_copy_id FROM coaching.plan_assignment WHERE coach_id = ?)""",
                DELETED_COACH, userId);
        update("UPDATE coaching.plan_assignment SET coach_id = ? WHERE coach_id = ?", DELETED_COACH, userId);
        update("""
                UPDATE coaching.plan_template SET copied_from = NULL
                WHERE copied_from IN (SELECT id FROM coaching.plan_template WHERE owner_id = ?)""", userId);
        update("DELETE FROM coaching.plan_template WHERE owner_id = ?", userId);
    }

    private List<Map<String, Object>> both(String sql, UUID userId) {
        return jdbc.sql(sql).params(userId, userId).query().listOfRows();
    }

    private void update(String sql, Object... params) {
        jdbc.sql(sql).params(params).update();
    }
}
