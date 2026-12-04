package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.NotificationPreferences;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import java.util.HashSet;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Adapter: keeps the switches that are off in {@code notification.notification_preference}, one row each. The table
 * has no rules and no relations, so plain SQL is simpler here than a JPA entity with a three-part key.
 */
@Component
class JdbcNotificationPreferenceRepository implements NotificationPreferenceRepository {

    private final JdbcClient jdbc;

    JdbcNotificationPreferenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public NotificationPreferences findFor(UserId userId) {
        var off = new HashSet<NotificationPreferences.Switch>(jdbc.sql("""
                        SELECT type, channel FROM notification.notification_preference WHERE user_id = ?""")
                .param(userId.value())
                .query((row, number) -> new NotificationPreferences.Switch(
                        NotificationType.valueOf(row.getString("type")), Channel.valueOf(row.getString("channel"))))
                .list());
        return NotificationPreferences.reconstitute(userId, off);
    }

    @Override
    public void save(NotificationPreferences preferences) {
        var userId = preferences.userId().value();
        jdbc.sql("DELETE FROM notification.notification_preference WHERE user_id = ?").param(userId).update();
        for (var off : preferences.off()) {
            jdbc.sql("INSERT INTO notification.notification_preference (user_id, type, channel) VALUES (?, ?, ?)")
                    .params(userId, off.type().name(), off.channel().name())
                    .update();
        }
    }
}
