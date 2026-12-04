package com.fitsync.notification.domain;

import java.util.List;
import java.util.Optional;

/** Stores in-app notifications (FR-24). */
public interface NotificationRepository {

    /** Inserts a new notification or replaces the stored one with the same id. */
    void save(Notification notification);

    Optional<Notification> findById(NotificationId id);

    /** The recipient's latest notifications, the newest first, at most {@code limit}. */
    List<Notification> findLatestFor(UserId recipient, int limit);
}
