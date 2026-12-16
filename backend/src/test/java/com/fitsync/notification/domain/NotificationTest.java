package com.fitsync.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-24: a notification for one person, read only by them. */
class NotificationTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-22T18:00:00Z");

    private final Notification notification = Notification.create(NotificationId.newId(), ANA,
            NotificationType.PERSONAL_RECORD, "New personal record: Bench Press", "You lifted 85 kg.", NOW);

    @Test
    void aNewNotificationIsUnread() {
        assertThat(notification.recipientId()).isEqualTo(ANA);
        assertThat(notification.type()).isEqualTo(NotificationType.PERSONAL_RECORD);
        assertThat(notification.title()).isEqualTo("New personal record: Bench Press");
        assertThat(notification.body()).isEqualTo("You lifted 85 kg.");
        assertThat(notification.createdAt()).isEqualTo(NOW);
        assertThat(notification.isRead()).isFalse();
        assertThat(notification.readAt()).isEmpty();
    }

    @Test
    void onlyTheRecipientMarksItReadAndTheFirstTimeIsKept() {
        assertThat(notification.markRead(new UserId(UUID.randomUUID()), NOW))
                .isEqualTo(Result.failure(NotificationErrors.NOTIFICATION_NOT_FOUND));
        assertThat(notification.isRead()).isFalse();

        notification.markRead(ANA, NOW.plusSeconds(60)).orElseThrow();
        notification.markRead(ANA, NOW.plusSeconds(120)).orElseThrow();

        assertThat(notification.readAt()).hasValue(NOW.plusSeconds(60));
    }

    @Test
    void theTextMustFit() {
        var id = NotificationId.newId();
        assertThatIllegalArgumentException().isThrownBy(() ->
                Notification.create(id, ANA, NotificationType.NEW_PLAN, " ", "body", NOW));
        assertThatIllegalArgumentException().isThrownBy(() ->
                Notification.create(id, ANA, NotificationType.NEW_PLAN, "x".repeat(121), "body", NOW));
        assertThatIllegalArgumentException().isThrownBy(() ->
                Notification.create(id, ANA, NotificationType.NEW_PLAN, "title", "x".repeat(1001), NOW));
        assertThat(Notification.reconstitute(id, ANA, NotificationType.NEW_PLAN, "t", "b", null, NOW, NOW).isRead())
                .isTrue();
    }

    @Test
    void idsAreValues() {
        var uuid = UUID.randomUUID();
        assertThat(new NotificationId(uuid)).isEqualTo(new NotificationId(uuid)).hasToString(uuid.toString());
        assertThat(new UserId(uuid)).hasToString(uuid.toString());
        assertThat(NotificationId.newId()).isNotEqualTo(NotificationId.newId());
    }
}
