package com.fitsync.notification.domain;

/**
 * <b>Factory Method – the Product</b>, and <b>Decorator – the Component.</b> Delivers a message on one channel
 * (FR-24). Concrete senders do the delivery (in the app, by email); decorators wrap a sender to add logging, retries or
 * a rate limit without changing it.
 */
public interface NotificationSender {

    /**
     * Delivers the message, or says why it did not.
     *
     * @throws DeliveryFailedException when the channel failed (e.g. the mail server is down)
     */
    Delivery send(Message message);
}
