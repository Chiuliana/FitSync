package com.fitsync.notification.domain;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/**
 * <b>Decorator – a Concrete Decorator.</b> Logs every message and its outcome: sent, skipped, or failed (FR-24,
 * NFR-10). It uses the JDK's {@code System.Logger}, so the domain stays free of logging libraries; Spring Boot routes
 * it to the application's log.
 */
public final class LoggingSenderDecorator extends SenderDecorator {

    private final Logger log;
    private final Channel channel;

    public LoggingSenderDecorator(NotificationSender wrapped, Channel channel) {
        this(wrapped, channel, System.getLogger(LoggingSenderDecorator.class.getName()));
    }

    LoggingSenderDecorator(NotificationSender wrapped, Channel channel, Logger log) {
        super(wrapped);
        this.channel = channel;
        this.log = log;
    }

    @Override
    public Delivery send(Message message) {
        try {
            var delivery = super.send(message);
            log.log(Level.INFO, "Notification {0} ({1}) to user {2} on {3}: {4}",
                    message.id(), message.type(), message.recipient(), channel, delivery);
            return delivery;
        } catch (RuntimeException failure) {
            log.log(Level.WARNING, "Notification " + message.id() + " (" + message.type() + ") to user "
                    + message.recipient() + " on " + channel + " failed", failure);
            throw failure;
        }
    }
}
