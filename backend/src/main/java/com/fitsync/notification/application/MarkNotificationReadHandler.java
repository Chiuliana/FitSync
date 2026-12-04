package com.fitsync.notification.application;

import com.fitsync.notification.domain.NotificationErrors;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;

/** FR-24: marks a notification read; somebody else's notification is "not found" (NFR-02). */
public final class MarkNotificationReadHandler
        implements CommandHandler<MarkNotificationReadCommand, Result<NotificationView>> {

    private final NotificationRepository notifications;
    private final Clock clock;

    public MarkNotificationReadHandler(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Class<MarkNotificationReadCommand> commandType() {
        return MarkNotificationReadCommand.class;
    }

    @Override
    public Result<NotificationView> handle(MarkNotificationReadCommand command) {
        var found = notifications.findById(new NotificationId(command.notificationId()));
        if (found.isEmpty()) {
            return Result.failure(NotificationErrors.NOTIFICATION_NOT_FOUND);
        }
        return found.get().markRead(new UserId(command.userId()), clock.instant()).map(read -> {
            notifications.save(read);
            return NotificationView.of(read);
        });
    }
}
