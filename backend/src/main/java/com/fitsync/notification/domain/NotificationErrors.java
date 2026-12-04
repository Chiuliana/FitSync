package com.fitsync.notification.domain;

import com.fitsync.sharedkernel.DomainError;

/** The Notification module's expected failures, each with a stable code for the API. */
public final class NotificationErrors {

    public static final DomainError NOTIFICATION_NOT_FOUND =
            new DomainError("notification.not-found", "There is no such notification for you");
    public static final DomainError PREFERENCE_UNKNOWN =
            new DomainError("notification.preference.unknown",
                    "The type must be NEW_PLAN, PERSONAL_RECORD, PROGRESSION_SUGGESTION, CHALLENGE_INVITATION or "
                            + "CHALLENGE_FINISHED, and the channel IN_APP or EMAIL");

    private NotificationErrors() {
    }
}
