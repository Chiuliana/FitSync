package com.fitsync.coaching.web;

import com.fitsync.coaching.application.CoachLinkView;
import com.fitsync.coaching.application.EndCoachLinkCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** What both sides of a coach–client link may do with it (FR-17). */
@RestController
@PreAuthorize("hasAnyRole('COACH', 'CLIENT')")
class CoachLinkController {

    private final CommandDispatcher commands;

    CoachLinkController(CommandDispatcher commands) {
        this.commands = commands;
    }

    /** {@code POST /api/v1/coach-links/{id}/end}: the coach or the client ends the coaching; the link stays as history. */
    @PostMapping("/api/v1/coach-links/{id}/end")
    ResponseEntity<?> end(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return switch (commands.dispatch(new EndCoachLinkCommand(UUID.fromString(token.getSubject()), id))) {
            case Result.Success<CoachLinkView>(CoachLinkView link) -> ResponseEntity.ok(link);
            case Result.Failure<CoachLinkView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }
}
