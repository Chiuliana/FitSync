package com.fitsync.notification.domain;

/**
 * <b>Factory Method – the Creator.</b> Delivers notifications on one channel (FR-24). How to deliver depends on the
 * channel, so the sender is made by the <b>factory method</b> {@link #createSender()}, which each concrete creator
 * implements ({@code InAppSenderCreator}, {@code EmailSenderCreator}). {@link #deliver(Message)} uses the sender
 * without knowing its class, so the use case that notifies works the same for every channel, and a new channel (push,
 * SMS) is one new creator.
 * <p>
 * The sender is made once, the first time it is needed, and then reused: a decorated sender keeps state (the rate
 * limiter's counts), which must live as long as the creator.
 */
public abstract class NotificationSenderCreator {

    private volatile NotificationSender sender;

    /** The factory method: makes this channel's sender, decorated as the channel needs. */
    protected abstract NotificationSender createSender();

    /** The channel this creator delivers on. */
    public abstract Channel channel();

    /** Delivers the message with this channel's sender. */
    public final Delivery deliver(Message message) {
        return sender().send(message);
    }

    private NotificationSender sender() {
        var current = sender;
        if (current == null) {
            synchronized (this) {
                current = sender;
                if (current == null) {
                    current = createSender();
                    sender = current;
                }
            }
        }
        return current;
    }
}
