package com.fitsync.social.application;

import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.UserId;
import java.time.Instant;
import java.util.UUID;

/**
 * A friendship as one of the two people sees it (FR-19): who the other person is, and whether the viewer sent the
 * request or received it (only a received, pending request can be answered).
 *
 * @param direction {@code SENT} or {@code RECEIVED}, seen from the viewer
 */
public record FriendshipView(UUID id, UUID friendId, String friendEmail, String status, String direction,
                             Instant requestedAt, Instant respondedAt) {

    static FriendshipView of(Friendship friendship, UserId viewer, String friendEmail) {
        var friend = friendship.otherThan(viewer);
        return new FriendshipView(friendship.id().value(), friend.value(), friendEmail, friendship.status().name(),
                friendship.requesterId().equals(viewer) ? "SENT" : "RECEIVED", friendship.requestedAt(),
                friendship.respondedAt().orElse(null));
    }
}
