package com.fitsync.coaching.web;

import com.fitsync.coaching.application.AnswerInvitationCommand;
import com.fitsync.coaching.application.CoachLinkView;
import com.fitsync.coaching.application.GetCoachLinksHandler;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A client's coach and invitations: the client agrees before a coach sees their data. For clients only. */
@RestController
@RequestMapping("/api/v1/me/coaches")
@PreAuthorize("hasRole('CLIENT')")
class MyCoachController {

    private final CommandDispatcher commands;
    private final GetCoachLinksHandler getLinks;

    MyCoachController(CommandDispatcher commands, GetCoachLinksHandler getLinks) {
        this.commands = commands;
        this.getLinks = getLinks;
    }

    /** {@code GET /api/v1/me/coaches}: the client's coach and invitations, the latest first. */
    @GetMapping
    List<CoachLinkView> list(@AuthenticationPrincipal Jwt token) {
        return getLinks.forClient(userId(token));
    }

    /** {@code POST /api/v1/me/coaches/{id}/accept}. */
    @PostMapping("/{id}/accept")
    ResponseEntity<?> accept(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return answer(token, id, true);
    }

    /** {@code POST /api/v1/me/coaches/{id}/decline}. */
    @PostMapping("/{id}/decline")
    ResponseEntity<?> decline(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return answer(token, id, false);
    }

    private ResponseEntity<?> answer(Jwt token, UUID id, boolean accept) {
        return switch (commands.dispatch(new AnswerInvitationCommand(userId(token), id, accept))) {
            case Result.Success<CoachLinkView>(CoachLinkView link) -> ResponseEntity.ok(link);
            case Result.Failure<CoachLinkView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
