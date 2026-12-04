package com.fitsync.notification.application;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.NotificationPreferences;
import com.fitsync.notification.domain.NotificationType;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every switch of FR-25 in plain types: type → channel → on, e.g. {@code {"PERSONAL_RECORD": {"IN_APP": true,
 * "EMAIL": false}}}. Every type and channel is always present, in their declared order.
 */
public record PreferencesView(Map<String, Map<String, Boolean>> preferences) {

    static PreferencesView of(NotificationPreferences preferences) {
        var all = new LinkedHashMap<String, Map<String, Boolean>>();
        for (var type : NotificationType.values()) {
            var channels = new LinkedHashMap<String, Boolean>();
            for (var channel : Channel.values()) {
                channels.put(channel.name(), preferences.isOn(type, channel));
            }
            all.put(type.name(), channels);
        }
        return new PreferencesView(all);
    }
}
