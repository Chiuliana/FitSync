package com.fitsync.notification.application;

import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.UserId;
import java.util.UUID;

/** Reads the signed-in user's notification preferences (FR-25); everything on until they change something. */
public final class GetNotificationPreferencesHandler {

    private final NotificationPreferenceRepository preferences;

    public GetNotificationPreferencesHandler(NotificationPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    public PreferencesView handle(UUID userId) {
        return PreferencesView.of(preferences.findFor(new UserId(userId)));
    }
}
