package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Result;
import java.util.Locale;

/** The three roles of FitSync, each with distinct permissions (FR-02). */
public enum Role {
    CLIENT,
    COACH,
    ADMIN;

    /** Clients and coaches choose their role at registration; administrators are created by the system. */
    public boolean canSelfRegister() {
        return this != ADMIN;
    }

    public static Result<Role> parse(String raw) {
        if (raw == null) {
            return Result.failure(IdentityErrors.ROLE_UNKNOWN);
        }
        try {
            return Result.success(Role.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Result.failure(IdentityErrors.ROLE_UNKNOWN);
        }
    }
}
