package com.fitsync.coaching.web;

import com.fitsync.coaching.application.ClientSuggestionView;
import com.fitsync.coaching.application.GetSuggestionQueueHandler;
import com.fitsync.coaching.application.ReviewClientSuggestionCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** FR-18: the coach's review of their clients' progression suggestions. Coaches only. */
@RestController
@PreAuthorize("hasRole('COACH')")
class SuggestionReviewController {

    /** {@code decision}: APPROVE, MODIFY or BLOCK; {@code weightKg} and {@code targetReps} only with MODIFY. */
    record ReviewRequest(String decision, BigDecimal weightKg, Integer targetReps) {
    }

    private final CommandDispatcher commands;
    private final GetSuggestionQueueHandler queue;

    SuggestionReviewController(CommandDispatcher commands, GetSuggestionQueueHandler queue) {
        this.commands = commands;
        this.queue = queue;
    }

    /** {@code GET /api/v1/coach/suggestions}: what is waiting for the coach's review, the oldest first. */
    @GetMapping("/api/v1/coach/suggestions")
    List<ClientSuggestionView> queue(@AuthenticationPrincipal Jwt token) {
        return queue.handle(userId(token));
    }

    /** {@code PUT /api/v1/clients/{clientId}/suggestions/{id}} (specification, section 10). */
    @PutMapping("/api/v1/clients/{clientId}/suggestions/{id}")
    ResponseEntity<?> review(@AuthenticationPrincipal Jwt token, @PathVariable UUID clientId, @PathVariable UUID id,
                             @RequestBody ReviewRequest request) {
        return switch (commands.dispatch(new ReviewClientSuggestionCommand(userId(token), clientId, id,
                request.decision(), request.weightKg(), request.targetReps()))) {
            case Result.Success<ClientSuggestionView>(ClientSuggestionView reviewed) -> ResponseEntity.ok(reviewed);
            case Result.Failure<ClientSuggestionView>(DomainError error) -> CoachingProblems.toResponse(error);
        };
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
