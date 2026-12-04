package com.fitsync.notification.application;

import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.UserId;
import java.util.List;
import java.util.UUID;

/** FR-24: the user's latest notifications, the newest first. */
public final class GetNotificationsHandler {

    /** How many the list shows; older ones stay stored. */
    public static final int LIMIT = 50;

    private final NotificationRepository notifications;

    public GetNotificationsHandler(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public List<NotificationView> handle(UUID userId) {
        return notifications.findLatestFor(new UserId(userId), LIMIT).stream().map(NotificationView::of).toList();
    }
}
