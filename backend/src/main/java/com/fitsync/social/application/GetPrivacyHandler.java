package com.fitsync.social.application;

import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.UserId;
import java.util.UUID;

/** FR-20: the client's own privacy settings; everything is private until they change it. */
public final class GetPrivacyHandler {

    private final PrivacySettingsRepository settings;

    public GetPrivacyHandler(PrivacySettingsRepository settings) {
        this.settings = settings;
    }

    public PrivacyView handle(UUID userId) {
        return PrivacyView.of(settings.findByUser(new UserId(userId)));
    }
}
