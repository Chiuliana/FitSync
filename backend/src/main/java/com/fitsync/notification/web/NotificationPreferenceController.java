package com.fitsync.notification.web;

import com.fitsync.notification.application.GetNotificationPreferencesHandler;
import com.fitsync.notification.application.PreferencesView;
import com.fitsync.notification.application.UpdateNotificationPreferencesCommand;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-25: the signed-in user's notification preferences per type and channel. Every role; only their own. */
@RestController
@RequestMapping("/api/v1/me/notification-preferences")
class NotificationPreferenceController {

    record PreferencesRequest(Map<String, Map<String, Boolean>> preferences) {
    }

    private final CommandDispatcher commands;
    private final GetNotificationPreferencesHandler getPreferences;

    NotificationPreferenceController(CommandDispatcher commands, GetNotificationPreferencesHandler getPreferences) {
        this.commands = commands;
        this.getPreferences = getPreferences;
    }

    @GetMapping
    PreferencesView get(@AuthenticationPrincipal Jwt token) {
        return getPreferences.handle(UUID.fromString(token.getSubject()));
    }

    /** Only the switches named change. */
    @PutMapping
    ResponseEntity<?> update(@AuthenticationPrincipal Jwt token, @RequestBody PreferencesRequest request) {
        var command = new UpdateNotificationPreferencesCommand(UUID.fromString(token.getSubject()),
                request.preferences());
        return switch (commands.dispatch(command)) {
            case Result.Success<PreferencesView>(PreferencesView view) -> ResponseEntity.ok(view);
            case Result.Failure<PreferencesView>(DomainError error) -> badRequest(error);
        };
    }

    private static ResponseEntity<ProblemDetail> badRequest(DomainError error) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.message());
        problem.setTitle(HttpStatus.BAD_REQUEST.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.badRequest().body(problem);
    }
}
