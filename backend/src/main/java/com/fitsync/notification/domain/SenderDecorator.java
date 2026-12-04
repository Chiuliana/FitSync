package com.fitsync.notification.domain;

import java.util.Objects;

/**
 * <b>Decorator – the Decorator.</b> A sender that wraps another sender and passes messages on to it (FR-24).
 * Subclasses add one thing each, before or after passing on, so the extras can be stacked in any order without
 * changing the sender they wrap: {@link LoggingSenderDecorator}, {@link RetrySenderDecorator},
 * {@link RateLimitSenderDecorator}.
 */
public abstract class SenderDecorator implements NotificationSender {

    protected final NotificationSender wrapped;

    protected SenderDecorator(NotificationSender wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped must not be null");
    }

    @Override
    public Delivery send(Message message) {
        return wrapped.send(message);
    }
}
