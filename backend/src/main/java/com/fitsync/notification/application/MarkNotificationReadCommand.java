package com.fitsync.notification.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** The user has seen one of their notifications (FR-24). */
public record MarkNotificationReadCommand(UUID userId, UUID notificationId)
        implements Command<Result<NotificationView>> {
}
