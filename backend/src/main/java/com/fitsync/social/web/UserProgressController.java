package com.fitsync.social.web;

import com.fitsync.social.application.GetUserProgressHandler;
import com.fitsync.social.application.UserProgressView;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-20: a client's progress as the signed-in user may see it, through the privacy Proxy. Clients and coaches: a
 * coach sees what a client shares at the {@code COACH} level or wider.
 */
@RestController
@PreAuthorize("hasAnyRole('CLIENT', 'COACH')")
class UserProgressController {

    private final GetUserProgressHandler getProgress;

    UserProgressController(GetUserProgressHandler getProgress) {
        this.getProgress = getProgress;
    }

    /**
     * {@code GET /api/v1/users/{id}/progress}: every part says whether it is visible. An unknown id answers like a
     * client who shares nothing, so the answer never reveals whether an account exists.
     */
    @GetMapping("/api/v1/users/{id}/progress")
    UserProgressView progress(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return getProgress.handle(UUID.fromString(token.getSubject()), id);
    }
}
