package com.fitsync.coaching.web;

import com.fitsync.coaching.application.CommentOnSessionCommand;
import com.fitsync.coaching.application.GetSessionCommentsHandler;
import com.fitsync.coaching.application.SessionCommentView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** FR-18: a coach's comments on their client's sessions, and the client's view of them. */
@RestController
class SessionCommentController {

    record CommentRequest(String text) {
    }

    private final CommandDispatcher commands;
    private final GetSessionCommentsHandler getComments;

    SessionCommentController(CommandDispatcher commands, GetSessionCommentsHandler getComments) {
        this.commands = commands;
        this.getComments = getComments;
    }

    /** {@code POST /api/v1/coach/clients/{clientId}/workouts/{workoutId}/comments}: only the active coach. */
    @PostMapping("/api/v1/coach/clients/{clientId}/workouts/{workoutId}/comments")
    @PreAuthorize("hasRole('COACH')")
    ResponseEntity<?> comment(@AuthenticationPrincipal Jwt token, @PathVariable UUID clientId,
                              @PathVariable UUID workoutId, @RequestBody CommentRequest request) {
        var command = new CommentOnSessionCommand(userId(token), clientId, workoutId, request.text());
        return switch (commands.dispatch(command)) {
            case Result.Success<SessionCommentView>(SessionCommentView view) ->
                    ResponseEntity.status(HttpStatus.CREATED).body(view);
            case Result.Failure<SessionCommentView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/coach/clients/{clientId}/comments}: the coach reads what they wrote, newest first. */
    @GetMapping("/api/v1/coach/clients/{clientId}/comments")
    @PreAuthorize("hasRole('COACH')")
    ResponseEntity<?> forCoach(@AuthenticationPrincipal Jwt token, @PathVariable UUID clientId) {
        return switch (getComments.forCoach(userId(token), clientId)) {
            case Result.Success<List<SessionCommentView>>(List<SessionCommentView> views) -> ResponseEntity.ok(views);
            case Result.Failure<List<SessionCommentView>>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/me/session-comments}: the comments on the client's own sessions, newest first. */
    @GetMapping("/api/v1/me/session-comments")
    @PreAuthorize("hasRole('CLIENT')")
    List<SessionCommentView> forClient(@AuthenticationPrincipal Jwt token) {
        return getComments.forClient(userId(token));
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
