package com.fitsync.social.application;

import com.fitsync.social.domain.ProgressReaders;
import com.fitsync.social.domain.UserId;
import java.util.UUID;

/**
 * FR-20: one client's progress as the signed-in user may see it. The handler asks {@link ProgressReaders} for a reader
 * for this viewer, which is always the privacy Proxy (pattern 6), so every part goes through the check (NFR-02).
 */
public final class GetUserProgressHandler {

    private final ProgressReaders readers;

    public GetUserProgressHandler(ProgressReaders readers) {
        this.readers = readers;
    }

    public UserProgressView handle(UUID viewerId, UUID ownerId) {
        var reader = readers.forViewer(new UserId(viewerId));
        var owner = new UserId(ownerId);
        return UserProgressView.of(ownerId, reader.latestWeight(owner), reader.recentWorkouts(owner));
    }
}
