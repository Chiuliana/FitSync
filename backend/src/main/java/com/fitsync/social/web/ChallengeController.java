package com.fitsync.social.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.application.CancelChallengeCommand;
import com.fitsync.social.application.ChallengeView;
import com.fitsync.social.application.CreateChallengeCommand;
import com.fitsync.social.application.GetChallengesHandler;
import com.fitsync.social.application.InviteToChallengeCommand;
import com.fitsync.social.application.JoinChallengeCommand;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-22: challenges between friends. Clients only. */
@RestController
@RequestMapping("/api/v1/challenges")
@PreAuthorize("hasRole('CLIENT')")
class ChallengeController {

    /** "{@code workouts} workouts in {@code days} days", from {@code startDate}. */
    record CreateRequest(int workouts, int days, LocalDate startDate) {
    }

    /** {@code friendId}: the friend's user id, as {@code GET /friends} gives it. */
    record InviteRequest(UUID friendId) {
    }

    private final CommandDispatcher commands;
    private final GetChallengesHandler getChallenges;

    ChallengeController(CommandDispatcher commands, GetChallengesHandler getChallenges) {
        this.commands = commands;
        this.getChallenges = getChallenges;
    }

    /** {@code POST /api/v1/challenges}: creates a draft challenge with the creator in it. */
    @PostMapping
    ResponseEntity<?> create(@AuthenticationPrincipal Jwt token, @RequestBody CreateRequest request) {
        return toResponse(commands.dispatch(new CreateChallengeCommand(userId(token), request.workouts(),
                request.days(), request.startDate())), HttpStatus.CREATED);
    }

    /** {@code POST /api/v1/challenges/{id}/invitations}: the creator invites a friend. */
    @PostMapping("/{id}/invitations")
    ResponseEntity<?> invite(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @RequestBody InviteRequest request) {
        return toResponse(commands.dispatch(new InviteToChallengeCommand(userId(token), id, request.friendId())),
                HttpStatus.OK);
    }

    /** {@code POST /api/v1/challenges/{id}/join}: an invited client joins. */
    @PostMapping("/{id}/join")
    ResponseEntity<?> join(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return toResponse(commands.dispatch(new JoinChallengeCommand(userId(token), id)), HttpStatus.OK);
    }

    /** {@code POST /api/v1/challenges/{id}/cancel}: the creator calls it off before it starts. */
    @PostMapping("/{id}/cancel")
    ResponseEntity<?> cancel(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return toResponse(commands.dispatch(new CancelChallengeCommand(userId(token), id)), HttpStatus.OK);
    }

    /** {@code GET /api/v1/challenges}: the client's challenges, the latest created first. */
    @GetMapping
    List<ChallengeView> list(@AuthenticationPrincipal Jwt token) {
        return getChallenges.handle(userId(token));
    }

    private static ResponseEntity<?> toResponse(Result<ChallengeView> result, HttpStatus success) {
        return switch (result) {
            case Result.Success<ChallengeView>(ChallengeView challenge) ->
                    ResponseEntity.status(success).body(challenge);
            case Result.Failure<ChallengeView>(DomainError error) -> SocialProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
