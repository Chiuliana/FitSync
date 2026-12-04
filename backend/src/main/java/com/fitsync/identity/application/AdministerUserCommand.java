package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/**
 * Use case FR-29: an administrator changes another account's role and/or status.
 *
 * @param role   CLIENT, COACH or ADMIN; {@code null} keeps it
 * @param status ACTIVE or SUSPENDED; {@code null} keeps it
 */
public record AdministerUserCommand(UUID adminId, UUID userId, String role, String status)
        implements Command<Result<AdminUserView>> {
}
