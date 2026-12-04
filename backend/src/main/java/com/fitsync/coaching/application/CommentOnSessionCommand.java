package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** Use case FR-18: a coach comments on one of their active client's completed workouts. */
public record CommentOnSessionCommand(UUID coachId, UUID clientId, UUID workoutId, String text)
        implements Command<Result<SessionCommentView>> {
}
