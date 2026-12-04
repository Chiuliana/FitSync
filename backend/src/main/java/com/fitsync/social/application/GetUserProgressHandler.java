package com.fitsync.social.application;

import com.fitsync.social.domain.PrivacyProgressProxy;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.ProgressReader;
import com.fitsync.social.domain.RelationshipResolver;
import com.fitsync.social.domain.UserId;
import java.util.UUID;

/**
 * FR-20: one client's progress as the signed-in user may see it. The handler never reads progress directly: it puts
 * a {@link PrivacyProgressProxy} for this viewer in front of the real reader and asks the proxy, so every part goes
 * through the privacy check (NFR-02).
 */
public final class GetUserProgressHandler {

    private final ProgressReader realReader;
    private final PrivacySettingsRepository settings;
    private final RelationshipResolver relationships;

    public GetUserProgressHandler(ProgressReader realReader, PrivacySettingsRepository settings,
                                  RelationshipResolver relationships) {
        this.realReader = realReader;
        this.settings = settings;
        this.relationships = relationships;
    }

    public UserProgressView handle(UUID viewerId, UUID ownerId) {
        ProgressReader reader = new PrivacyProgressProxy(realReader, new UserId(viewerId), settings, relationships);
        var owner = new UserId(ownerId);
        return UserProgressView.of(ownerId, reader.latestWeight(owner), reader.recentWorkouts(owner));
    }
}
