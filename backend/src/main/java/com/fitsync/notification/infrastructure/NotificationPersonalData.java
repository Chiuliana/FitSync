package com.fitsync.notification.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * GDPR (FR-30): the user's notifications and notification preferences. Other people's notifications that contain the
 * user's email go too: what they announce (the coach's plan, the creator's challenge) is deleted with the account.
 */
@Component
class NotificationPersonalData implements PersonalData {

    private final JdbcClient jdbc;

    NotificationPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return "notification";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("notifications", jdbc.sql("SELECT * FROM notification.notification WHERE recipient_id = ?")
                .param(userId).query().listOfRows());
        data.put("preferences", jdbc.sql("SELECT * FROM notification.notification_preference WHERE user_id = ?")
                .param(userId).query().listOfRows());
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM notification.notification WHERE recipient_id = ? OR mentioned_user_id = ?")
                .params(userId, userId).update();
        jdbc.sql("DELETE FROM notification.notification_preference WHERE user_id = ?").param(userId).update();
    }
}
