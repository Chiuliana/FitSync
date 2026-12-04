package com.fitsync.identity.application;

import com.fitsync.identity.domain.User;
import java.time.Instant;
import java.util.UUID;

/** One account as the administrator sees it (FR-29). */
public record AdminUserView(UUID id, String email, String role, String status, Instant registeredAt) {

    static AdminUserView of(User user) {
        return new AdminUserView(user.id().value(), user.email().value(), user.role().name(), user.status().name(),
                user.registeredAt());
    }
}
