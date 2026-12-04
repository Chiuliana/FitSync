package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A coach's comment on one of their client's completed workouts (FR-18), e.g. "Great depth on the squats, keep the
 * bar path over the mid-foot." The client sees it under the workout.
 */
public record SessionComment(UUID id, CoachId coach, ClientId client, UUID workoutId, String text, Instant createdAt) {

    public static final int MAX_LENGTH = 500;

    public SessionComment {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(coach, "coach must not be null");
        Objects.requireNonNull(client, "client must not be null");
        Objects.requireNonNull(workoutId, "workoutId must not be null");
        Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    /** Trims the text; it must have 1 to {@value #MAX_LENGTH} characters. */
    public static Result<String> parseText(String raw) {
        var text = raw == null ? "" : raw.strip();
        return text.isEmpty() || text.length() > MAX_LENGTH
                ? Result.failure(CoachingErrors.COMMENT_INVALID)
                : Result.success(text);
    }
}
