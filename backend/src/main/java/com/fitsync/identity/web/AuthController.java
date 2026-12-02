package com.fitsync.identity.web;

import com.fitsync.identity.application.LogInCommand;
import com.fitsync.identity.application.LoggedIn;
import com.fitsync.identity.application.RegisterUserCommand;
import com.fitsync.identity.application.RegisteredUser;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registration and login (FR-01, FR-02). Both endpoints are open to everyone (see SecurityConfiguration).
 * The controller only translates: JSON → command → dispatcher → HTTP status and JSON.
 */
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    record RegisterRequest(String email, String password, String role) {
        @Override
        public String toString() {
            return "RegisterRequest[email=" + email + ", password=******, role=" + role + "]";
        }
    }

    record LogInRequest(String email, String password) {
        @Override
        public String toString() {
            return "LogInRequest[email=" + email + ", password=******]";
        }
    }

    record TokenResponse(String accessToken, String tokenType, Instant expiresAt) {
        static TokenResponse bearer(LoggedIn loggedIn) {
            return new TokenResponse(loggedIn.accessToken(), "Bearer", loggedIn.expiresAt());
        }
    }

    private final CommandDispatcher commands;

    AuthController(CommandDispatcher commands) {
        this.commands = commands;
    }

    @PostMapping("/register")
    ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        var command = new RegisterUserCommand(request.email(), request.password(), request.role());
        return switch (commands.dispatch(command)) {
            case Result.Success<RegisteredUser>(RegisteredUser user) -> ResponseEntity.status(HttpStatus.CREATED).body(user);
            case Result.Failure<RegisteredUser>(DomainError error) -> IdentityProblems.toResponse(error);
        };
    }

    @PostMapping("/login")
    ResponseEntity<?> logIn(@RequestBody LogInRequest request) {
        return switch (commands.dispatch(new LogInCommand(request.email(), request.password()))) {
            case Result.Success<LoggedIn>(LoggedIn loggedIn) -> ResponseEntity.ok(TokenResponse.bearer(loggedIn));
            case Result.Failure<LoggedIn>(DomainError error) -> IdentityProblems.toResponse(error);
        };
    }
}
