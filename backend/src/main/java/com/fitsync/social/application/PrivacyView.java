package com.fitsync.social.application;

import com.fitsync.social.domain.PrivacySettings;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A client's privacy settings as the API shows them (FR-20): every kind of data with its level, e.g.
 * {@code {"WEIGHT": "FRIENDS", "PHOTOS": "PRIVATE", "WORKOUTS": "PUBLIC", "NUTRITION": "COACH"}}.
 */
public record PrivacyView(Map<String, String> visibility) {

    static PrivacyView of(PrivacySettings settings) {
        var visibility = new LinkedHashMap<String, String>();
        settings.levels().forEach((type, level) -> visibility.put(type.name(), level.name()));
        return new PrivacyView(visibility);
    }
}
