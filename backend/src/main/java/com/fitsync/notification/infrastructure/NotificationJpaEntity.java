package com.fitsync.notification.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A row of {@code notification.notification} (FR-24). */
@Entity
@Table(name = "notification", schema = "notification")
class NotificationJpaEntity {

    @Id
    private UUID id;

    @Column(name = "recipient_id", nullable = false)
    private UUID recipientId;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1000)
    private String body;

    @Column(name = "mentioned_user_id")
    private UUID mentionedUserId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    /** Required by JPA. */
    protected NotificationJpaEntity() {
    }

    NotificationJpaEntity(UUID id, UUID recipientId, String type, String title, String body, UUID mentionedUserId,
                          Instant createdAt, Instant readAt) {
        this.id = id;
        this.recipientId = recipientId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.mentionedUserId = mentionedUserId;
        this.createdAt = createdAt;
        this.readAt = readAt;
    }

    UUID getId() {
        return id;
    }

    UUID getRecipientId() {
        return recipientId;
    }

    String getType() {
        return type;
    }

    String getTitle() {
        return title;
    }

    String getBody() {
        return body;
    }

    UUID getMentionedUserId() {
        return mentionedUserId;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getReadAt() {
        return readAt;
    }
}
