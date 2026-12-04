package com.fitsync.notification.domain;

/** Port: where users' notification preferences are kept. */
public interface NotificationPreferenceRepository {

    /** The user's preferences; everything on when they never changed one. */
    NotificationPreferences findFor(UserId userId);

    void save(NotificationPreferences preferences);
}
