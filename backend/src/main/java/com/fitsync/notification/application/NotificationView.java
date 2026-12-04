package com.fitsync.notification.application;

import com.fitsync.notification.domain.Notification;
import java.time.Instant;
import java.util.UUID;

/** A notification as the API shows it (FR-24). */
public record NotificationView(UUID id, String type, String title, String body, Instant createdAt, boolean read) {

    static NotificationView of(Notification notification) {
        return new NotificationView(notification.id().value(), notification.type().name(), notification.title(),
                notification.body(), notification.createdAt(), notification.isRead());
    }
}
