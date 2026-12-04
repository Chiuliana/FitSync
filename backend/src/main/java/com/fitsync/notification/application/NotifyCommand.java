package com.fitsync.notification.application;

import com.fitsync.notification.domain.NotificationType;
import com.fitsync.sharedkernel.Command;
import java.util.UUID;

/**
 * Tell {@code userId} that something happened (FR-24). Sent by Notification's listeners of other modules' public
 * events, one per person to tell.
 *
 * @return the new notification's id
 */
public record NotifyCommand(UUID userId, NotificationType type, String title, String body) implements Command<UUID> {
}
