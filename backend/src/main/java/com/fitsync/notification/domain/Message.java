package com.fitsync.notification.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * What a sender delivers (FR-24): one notification for one person, the same for every channel.
 *
 * @param email the recipient's address, if known; the email channel skips a message without one
 * @param mentioned the person whose email the text contains, if any: their data too (GDPR, FR-30)
 */
public record Message(NotificationId id, UserId recipient, String email, NotificationType type, String title,
                      String body, UserId mentioned) {

    /** A message whose text names nobody. */
    public Message(NotificationId id, UserId recipient, String email, NotificationType type, String title,
                   String body) {
        this(id, recipient, email, type, title, body, null);
    }

    public Message {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(recipient, "recipient must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(body, "body must not be null");
    }

    public Optional<String> emailAddress() {
        return Optional.ofNullable(email).filter(address -> !address.isBlank());
    }
}
