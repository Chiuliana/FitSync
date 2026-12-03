package com.fitsync.social.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.application.AnswerFriendRequestCommand;
import com.fitsync.social.application.FriendshipView;
import com.fitsync.social.application.GetFriendsHandler;
import com.fitsync.social.application.SendFriendRequestCommand;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-19: friend requests. Clients only. */
@RestController
@RequestMapping("/api/v1/friends")
@PreAuthorize("hasRole('CLIENT')")
class FriendController {

    record FriendRequest(String email) {
    }

    /** {@code answer}: ACCEPT or REJECT. */
    record AnswerRequest(String answer) {
    }

    private final CommandDispatcher commands;
    private final GetFriendsHandler getFriends;

    FriendController(CommandDispatcher commands, GetFriendsHandler getFriends) {
        this.commands = commands;
        this.getFriends = getFriends;
    }

    /** {@code POST /api/v1/friends}: asks the client registered with this email to be friends. */
    @PostMapping
    ResponseEntity<?> send(@AuthenticationPrincipal Jwt token, @RequestBody FriendRequest request) {
        return toResponse(commands.dispatch(new SendFriendRequestCommand(userId(token), request.email())),
                HttpStatus.CREATED);
    }

    /** {@code PUT /api/v1/friends/{id}}: the addressee accepts or rejects the request. */
    @PutMapping("/{id}")
    ResponseEntity<?> answer(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @RequestBody AnswerRequest request) {
        return toResponse(commands.dispatch(new AnswerFriendRequestCommand(userId(token), id, request.answer())),
                HttpStatus.OK);
    }

    /** {@code GET /api/v1/friends}: friends and waiting requests, sent or received, the latest first. */
    @GetMapping
    List<FriendshipView> list(@AuthenticationPrincipal Jwt token) {
        return getFriends.handle(userId(token));
    }

    private static ResponseEntity<?> toResponse(Result<FriendshipView> result, HttpStatus success) {
        return switch (result) {
            case Result.Success<FriendshipView>(FriendshipView friendship) ->
                    ResponseEntity.status(success).body(friendship);
            case Result.Failure<FriendshipView>(DomainError error) -> SocialProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
