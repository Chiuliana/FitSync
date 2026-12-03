package com.fitsync.coaching.web;

import com.fitsync.coaching.application.ClientProgressView;
import com.fitsync.coaching.application.CoachLinkView;
import com.fitsync.coaching.application.GetClientProgressHandler;
import com.fitsync.coaching.application.GetCoachLinksHandler;
import com.fitsync.coaching.application.InviteClientCommand;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A coach's clients and invitations (decision of week 5: invite and accept), for coaches only. */
@RestController
@RequestMapping("/api/v1/coach/clients")
@PreAuthorize("hasRole('COACH')")
class CoachClientController {

    record InviteRequest(String email) {
    }

    private final CommandDispatcher commands;
    private final GetCoachLinksHandler getLinks;
    private final GetClientProgressHandler getProgress;

    CoachClientController(CommandDispatcher commands, GetCoachLinksHandler getLinks,
                          GetClientProgressHandler getProgress) {
        this.commands = commands;
        this.getLinks = getLinks;
        this.getProgress = getProgress;
    }

    /** {@code POST /api/v1/coach/clients}: invites the client registered with this email. */
    @PostMapping
    ResponseEntity<?> invite(@AuthenticationPrincipal Jwt token, @RequestBody InviteRequest request) {
        return switch (commands.dispatch(new InviteClientCommand(userId(token), request.email()))) {
            case Result.Success<CoachLinkView>(CoachLinkView link) -> ResponseEntity.status(HttpStatus.CREATED).body(link);
            case Result.Failure<CoachLinkView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/coach/clients}: the coach's clients and invitations, the latest first. */
    @GetMapping
    List<CoachLinkView> list(@AuthenticationPrincipal Jwt token) {
        return getLinks.forCoach(userId(token));
    }

    /** {@code GET /api/v1/coach/clients/{id}/progress} (specification, section 10): only the client's coach. */
    @GetMapping("/{id}/progress")
    ResponseEntity<?> progress(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return switch (getProgress.handle(userId(token), id)) {
            case Result.Success<ClientProgressView>(ClientProgressView progress) -> ResponseEntity.ok(progress);
            case Result.Failure<ClientProgressView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
