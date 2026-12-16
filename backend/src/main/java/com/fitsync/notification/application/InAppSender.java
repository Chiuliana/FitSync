package com.fitsync.notification.application;

import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.Notification;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.NotificationSender;
import java.time.Clock;

/** <b>Factory Method – a Concrete Product.</b> Delivers in the app: stores the notification for the recipient. */
final class InAppSender implements NotificationSender {

    private final NotificationRepository notifications;
    private final Clock clock;

    InAppSender(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Delivery send(Message message) {
        notifications.save(Notification.create(message.id(), message.recipient(), message.type(), message.title(),
                message.body(), message.mentioned(), clock.instant()));
        return Delivery.SENT;
    }
}
