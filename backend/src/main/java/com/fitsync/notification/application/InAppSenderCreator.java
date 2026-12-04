package com.fitsync.notification.application;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.LoggingSenderDecorator;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.NotificationSender;
import com.fitsync.notification.domain.NotificationSenderCreator;
import java.time.Clock;

/**
 * <b>Factory Method – a Concrete Creator.</b> The in-app channel: its factory method makes an {@link InAppSender},
 * wrapped only in logging. It needs no retries (it writes to our own database, in the same transaction) and no rate
 * limit (the list in the app is where every notification belongs).
 */
public final class InAppSenderCreator extends NotificationSenderCreator {

    private final NotificationRepository notifications;
    private final Clock clock;

    public InAppSenderCreator(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    protected NotificationSender createSender() {
        return new LoggingSenderDecorator(new InAppSender(notifications, clock), Channel.IN_APP);
    }

    @Override
    public Channel channel() {
        return Channel.IN_APP;
    }
}
