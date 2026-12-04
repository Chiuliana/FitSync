package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.SessionComment;
import java.time.Instant;
import java.util.UUID;

/** A coach's comment on a session (FR-18), with the coach's email so the client knows who wrote it. */
public record SessionCommentView(UUID id, UUID workoutId, String text, Instant createdAt, UUID coachId,
                                 String coachEmail) {

    static SessionCommentView of(SessionComment comment, String coachEmail) {
        return new SessionCommentView(comment.id(), comment.workoutId(), comment.text(), comment.createdAt(),
                comment.coach().value(), coachEmail);
    }
}
