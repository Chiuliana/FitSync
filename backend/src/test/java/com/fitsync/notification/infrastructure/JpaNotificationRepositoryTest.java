package com.fitsync.notification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.notification.domain.Notification;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Notifications against a real PostgreSQL (FR-24). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaNotificationRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-22T18:00:00Z");

    @Autowired
    JpaNotificationRepository notifications;

    private final UserId ana = new UserId(UUID.randomUUID());

    @Test
    void savesAndMarksRead() {
        var notification = store(ana, NOW);

        var found = notifications.findById(notification.id()).orElseThrow();
        assertThat(found.type()).isEqualTo(NotificationType.PERSONAL_RECORD);
        assertThat(found.title()).isEqualTo("New personal record");
        assertThat(found.isRead()).isFalse();

        found.markRead(ana, NOW.plusSeconds(60)).orElseThrow();
        notifications.save(found);
        assertThat(notifications.findById(notification.id()).orElseThrow().readAt()).hasValue(NOW.plusSeconds(60));
        assertThat(notifications.findById(NotificationId.newId())).isEmpty();
    }

    @Test
    void listsTheLatestOfOnePersonNewestFirst() {
        var older = store(ana, NOW);
        var newer = store(ana, NOW.plusSeconds(60));
        var newest = store(ana, NOW.plusSeconds(120));
        store(new UserId(UUID.randomUUID()), NOW);                                  // somebody else's

        assertThat(notifications.findLatestFor(ana, 2)).extracting(Notification::id)
                .containsExactly(newest.id(), newer.id());
        assertThat(notifications.findLatestFor(ana, 10)).extracting(Notification::id)
                .containsExactly(newest.id(), newer.id(), older.id());
    }

    private Notification store(UserId to, Instant at) {
        var notification = Notification.create(NotificationId.newId(), to, NotificationType.PERSONAL_RECORD,
                "New personal record", "You lifted 85 kg.", at);
        notifications.save(notification);
        return notification;
    }
}
