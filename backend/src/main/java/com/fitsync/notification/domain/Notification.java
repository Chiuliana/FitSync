package com.fitsync.notification.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A notification in the app (FR-24): what happened, for whom, and whether they have read it. Only the recipient may
 * mark it read; a notification belonging to somebody else is "not found" (NFR-02).
 */
public final class Notification extends AggregateRoot<NotificationId> {

    public static final int MAX_TITLE = 120;
    public static final int MAX_BODY = 1000;

    private final UserId recipientId;
    private final NotificationType type;
    private final String title;
    private final String body;
    private final Instant createdAt;
    private Instant readAt;

    private Notification(NotificationId id, UserId recipientId, NotificationType type, String title, String body,
                         Instant createdAt, Instant readAt) {
        super(id);
        this.recipientId = Objects.requireNonNull(recipientId, "recipientId must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.title = requireText(title, MAX_TITLE, "title");
        this.body = requireText(body, MAX_BODY, "body");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.readAt = readAt;
    }

    /** A new, unread notification. */
    public static Notification create(NotificationId id, UserId recipient, NotificationType type, String title,
                                      String body, Instant now) {
        return new Notification(id, recipient, type, title, body, now, null);
    }

    public static Notification reconstitute(NotificationId id, UserId recipient, NotificationType type, String title,
                                            String body, Instant createdAt, Instant readAt) {
        return new Notification(id, recipient, type, title, body, createdAt, readAt);
    }

    /** The recipient has seen it. Marking it again keeps the first time. */
    public Result<Notification> markRead(UserId by, Instant now) {
        if (!recipientId.equals(by)) {
            return Result.failure(NotificationErrors.NOTIFICATION_NOT_FOUND);
        }
        if (readAt == null) {
            readAt = Objects.requireNonNull(now, "now must not be null");
        }
        return Result.success(this);
    }

    public boolean isRead() {
        return readAt != null;
    }

    public UserId recipientId() {
        return recipientId;
    }

    public NotificationType type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String body() {
        return body;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Optional<Instant> readAt() {
        return Optional.ofNullable(readAt);
    }

    private static String requireText(String text, int max, String name) {
        if (text == null || text.isBlank() || text.length() > max) {
            throw new IllegalArgumentException(name + " must have 1 to " + max + " characters");
        }
        return text;
    }
}
