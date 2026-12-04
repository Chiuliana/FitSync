package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.UUID;

/** GDPR right to erasure (FR-30): the user deletes their own account, confirmed with their password. */
public record DeleteAccountCommand(UUID userId, String password) implements Command<Result<DeleteAccountCommand.Deleted>> {

    public record Deleted(UUID userId) {
    }
}
