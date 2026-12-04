package com.fitsync.identity.web;

import com.fitsync.identity.application.DeleteAccountCommand;
import com.fitsync.identity.application.ExportMyDataHandler;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GDPR (FR-30, NFR-03), for every role: {@code GET /me/data} downloads everything FitSync keeps about the signed-in
 * user; {@code POST /me/delete} erases the account after the password is confirmed. A POST, not a DELETE, because the
 * password travels in the body.
 */
@RestController
@RequestMapping("/api/v1/me")
class MyDataController {

    record DeleteRequest(String password) {
    }

    private final ExportMyDataHandler export;
    private final CommandDispatcher commands;

    MyDataController(ExportMyDataHandler export, CommandDispatcher commands) {
        this.export = export;
        this.commands = commands;
    }

    @GetMapping("/data")
    ResponseEntity<Map<String, Object>> download(@AuthenticationPrincipal Jwt token) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"fitsync-my-data.json\"")
                .body(export.handle(UUID.fromString(token.getSubject())));
    }

    @PostMapping("/delete")
    ResponseEntity<?> delete(@AuthenticationPrincipal Jwt token, @RequestBody DeleteRequest request) {
        var result = commands.dispatch(new DeleteAccountCommand(UUID.fromString(token.getSubject()), request.password()));
        return switch (result) {
            case Result.Success<DeleteAccountCommand.Deleted> deleted -> ResponseEntity.noContent().build();
            case Result.Failure<DeleteAccountCommand.Deleted>(DomainError error) -> IdentityProblems.toResponse(error);
        };
    }
}
