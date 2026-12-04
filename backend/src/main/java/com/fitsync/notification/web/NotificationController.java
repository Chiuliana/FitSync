package com.fitsync.notification.web;

import com.fitsync.notification.application.GetNotificationsHandler;
import com.fitsync.notification.application.MarkNotificationReadCommand;
import com.fitsync.notification.application.NotificationView;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-24: the signed-in user's notifications in the app. Every role; each user sees only their own. */
@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    private final CommandDispatcher commands;
    private final GetNotificationsHandler getNotifications;

    NotificationController(CommandDispatcher commands, GetNotificationsHandler getNotifications) {
        this.commands = commands;
        this.getNotifications = getNotifications;
    }

    /** {@code GET /api/v1/notifications}: the latest 50, the newest first. */
    @GetMapping
    List<NotificationView> list(@AuthenticationPrincipal Jwt token) {
        return getNotifications.handle(userId(token));
    }

    /** {@code PUT /api/v1/notifications/{id}/read}: marks one read. */
    @PutMapping("/{id}/read")
    ResponseEntity<?> markRead(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
        return switch (commands.dispatch(new MarkNotificationReadCommand(userId(token), id))) {
            case Result.Success<NotificationView>(NotificationView notification) -> ResponseEntity.ok(notification);
            case Result.Failure<NotificationView>(DomainError error) -> notFound(error);
        };
    }

    /** The only expected failure is "not found" (also for somebody else's notification, NFR-02). */
    private static ResponseEntity<ProblemDetail> notFound(DomainError error) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.message());
        problem.setTitle(HttpStatus.NOT_FOUND.getReasonPhrase());
        problem.setProperty("code", error.code());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
