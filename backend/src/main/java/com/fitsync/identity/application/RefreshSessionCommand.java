package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;

/** Use case FR-01: exchange a refresh token for a new access token and the next refresh token. */
public record RefreshSessionCommand(String refreshToken) implements Command<Result<RefreshOutcome>> {

    @Override
    public String toString() {
        return "RefreshSessionCommand[refreshToken=******]";
    }
}
