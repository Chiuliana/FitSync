package com.fitsync.social.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.application.ChangePrivacyCommand;
import com.fitsync.social.application.GetPrivacyHandler;
import com.fitsync.social.application.PrivacyView;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-20: a client's own privacy settings. Clients only; the client is always the one in the token. */
@RestController
@RequestMapping("/api/v1/me/privacy")
@PreAuthorize("hasRole('CLIENT')")
class PrivacyController {

    private final CommandDispatcher commands;
    private final GetPrivacyHandler getPrivacy;

    PrivacyController(CommandDispatcher commands, GetPrivacyHandler getPrivacy) {
        this.commands = commands;
        this.getPrivacy = getPrivacy;
    }

    /** {@code GET /api/v1/me/privacy}: the level of every kind of data. */
    @GetMapping
    PrivacyView get(@AuthenticationPrincipal Jwt token) {
        return getPrivacy.handle(userId(token));
    }

    /**
     * {@code PUT /api/v1/me/privacy}: body like the one {@code GET} returns, e.g.
     * {@code {"visibility": {"WEIGHT": "FRIENDS"}}}; kinds of data that are not listed keep their level.
     */
    @PutMapping
    ResponseEntity<?> change(@AuthenticationPrincipal Jwt token, @RequestBody PrivacyView request) {
        return switch (commands.dispatch(new ChangePrivacyCommand(userId(token), request.visibility()))) {
            case Result.Success<PrivacyView>(PrivacyView settings) -> ResponseEntity.ok(settings);
            case Result.Failure<PrivacyView>(DomainError error) -> SocialProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
