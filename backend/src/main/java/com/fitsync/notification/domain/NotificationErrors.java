package com.fitsync.notification.domain;

import com.fitsync.sharedkernel.DomainError;

/** The Notification module's expected failures, each with a stable code for the API. */
public final class NotificationErrors {

    public static final DomainError NOTIFICATION_NOT_FOUND =
            new DomainError("notification.not-found", "There is no such notification for you");

    private NotificationErrors() {
    }
}
