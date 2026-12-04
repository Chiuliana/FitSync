package com.fitsync.identity.web;

import com.fitsync.identity.application.AdminUserView;
import com.fitsync.identity.application.AdministerUserCommand;
import com.fitsync.identity.application.ListUsersHandler;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-29: users and roles, for administrators only. */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
class AdminUserController {

    /** Either field may be left out. */
    record ChangeRequest(String role, String status) {
    }

    private final CommandDispatcher commands;
    private final ListUsersHandler listUsers;

    AdminUserController(CommandDispatcher commands, ListUsersHandler listUsers) {
        this.commands = commands;
        this.listUsers = listUsers;
    }

    @GetMapping
    List<AdminUserView> list() {
        return listUsers.handle();
    }

    /** {@code PATCH /api/v1/admin/users/{id}}: e.g. {@code {"status": "SUSPENDED"}} or {@code {"role": "COACH"}}. */
    @PatchMapping("/{id}")
    ResponseEntity<?> change(@AuthenticationPrincipal Jwt token, @PathVariable UUID id,
                             @RequestBody ChangeRequest request) {
        var command = new AdministerUserCommand(UUID.fromString(token.getSubject()), id, request.role(),
                request.status());
        return switch (commands.dispatch(command)) {
            case Result.Success<AdminUserView>(AdminUserView user) -> ResponseEntity.ok(user);
            case Result.Failure<AdminUserView>(DomainError error) -> IdentityProblems.toResponse(error);
        };
    }
}
