package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.SessionComment;
import com.fitsync.coaching.domain.SessionCommentRepository;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** Reads the comments on a client's sessions (FR-18): for the client themself, or for their active coach. */
public final class GetSessionCommentsHandler {

    private final CoachClientRepository links;
    private final SessionCommentRepository comments;
    private final UserDirectory users;

    public GetSessionCommentsHandler(CoachClientRepository links, SessionCommentRepository comments,
                                     UserDirectory users) {
        this.links = links;
        this.comments = comments;
        this.users = users;
    }

    /** Every comment on the client's own sessions, the newest first, from any coach they had. */
    public List<SessionCommentView> forClient(UUID clientId) {
        return views(comments.findByClient(new ClientId(clientId)));
    }

    /** The comments on a client's sessions, for their active coach only. */
    public Result<List<SessionCommentView>> forCoach(UUID coachId, UUID clientId) {
        var client = new ClientId(clientId);
        if (links.findLive(new CoachId(coachId), client).filter(CoachClient::isActive).isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_COACHED);
        }
        return Result.success(views(comments.findByClient(client)));
    }

    private List<SessionCommentView> views(List<SessionComment> found) {
        var emails = users.emailsOf(found.stream().map(comment -> comment.coach().value()).collect(Collectors.toSet()));
        return found.stream().map(comment -> SessionCommentView.of(comment, emails.get(comment.coach().value()))).toList();
    }
}
