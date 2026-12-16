package com.fitsync.notification.domain;

/** What happened to a message on one channel (FR-24). A failure is an exception, not a value. */
public enum Delivery {
    /** Handed over: stored in the app, or accepted by the mail server. */
    SENT,
    /** Accepted, but not sent yet: it goes out in the background, and the outcome is logged then. */
    QUEUED,
    /** Not sent because the recipient got too many messages lately ({@link RateLimitSenderDecorator}). */
    RATE_LIMITED,
    /** Not sent because there is no address for this channel (e.g. no email known). */
    NO_ADDRESS
}
