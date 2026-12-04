package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.SessionComment;
import com.fitsync.coaching.domain.SessionCommentRepository;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.coaching.domain.WorkoutOwnership;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;

/**
 * Saves a coach's comment on a session (FR-18). Only the client's active coach may comment, and only on a workout
 * that client completed; otherwise the answer is "not found", so a stranger learns nothing (NFR-02).
 */
public final class CommentOnSessionHandler
        implements CommandHandler<CommentOnSessionCommand, Result<SessionCommentView>> {

    private final CoachClientRepository links;
    private final WorkoutOwnership workouts;
    private final SessionCommentRepository comments;
    private final UserDirectory users;
    private final Clock clock;

    public CommentOnSessionHandler(CoachClientRepository links, WorkoutOwnership workouts,
                                   SessionCommentRepository comments, UserDirectory users, Clock clock) {
        this.links = links;
        this.workouts = workouts;
        this.comments = comments;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Class<CommentOnSessionCommand> commandType() {
        return CommentOnSessionCommand.class;
    }

    @Override
    public Result<SessionCommentView> handle(CommentOnSessionCommand command) {
        var coach = new CoachId(command.coachId());
        var client = new ClientId(command.clientId());
        if (links.findLive(coach, client).filter(CoachClient::isActive).isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_COACHED);
        }
        if (!workouts.ownerOfCompleted(command.workoutId()).map(client::equals).orElse(false)) {
            return Result.failure(CoachingErrors.WORKOUT_NOT_FOUND);
        }
        return SessionComment.parseText(command.text()).map(text -> {
            var comment = new SessionComment(UUID.randomUUID(), coach, client, command.workoutId(), text,
                    clock.instant());
            comments.save(comment);
            return SessionCommentView.of(comment, users.emailsOf(Set.of(coach.value())).get(coach.value()));
        });
    }
}
