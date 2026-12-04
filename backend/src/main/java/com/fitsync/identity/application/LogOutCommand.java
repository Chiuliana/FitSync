package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;

/** Use case FR-01: end a session; the refresh token and every token of its family stop working. */
public record LogOutCommand(String refreshToken) implements Command<Result<LoggedOut>> {

    @Override
    public String toString() {
        return "LogOutCommand[refreshToken=******]";
    }
}
