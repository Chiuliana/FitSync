package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Notification;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Stores in-app notifications in PostgreSQL, schema {@code notification} (FR-24). */
@Component
class JpaNotificationRepository implements NotificationRepository {

    private final NotificationJpaRepository jpa;

    JpaNotificationRepository(NotificationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void save(Notification notification) {
        jpa.save(new NotificationJpaEntity(notification.id().value(), notification.recipientId().value(),
                notification.type().name(), notification.title(), notification.body(),
                notification.mentioned().map(UserId::value).orElse(null), notification.createdAt(),
                notification.readAt().orElse(null)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(NotificationId id) {
        return jpa.findById(id.value()).map(JpaNotificationRepository::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> findLatestFor(UserId recipient, int limit) {
        return jpa.findByRecipientIdOrderByCreatedAtDesc(recipient.value(), PageRequest.ofSize(limit)).stream()
                .map(JpaNotificationRepository::toDomain).toList();
    }

    private static Notification toDomain(NotificationJpaEntity row) {
        return Notification.reconstitute(new NotificationId(row.getId()), new UserId(row.getRecipientId()),
                NotificationType.valueOf(row.getType()), row.getTitle(), row.getBody(),
                row.getMentionedUserId() == null ? null : new UserId(row.getMentionedUserId()), row.getCreatedAt(),
                row.getReadAt());
    }
}
