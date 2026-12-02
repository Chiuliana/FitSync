package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;

/** Use case FR-01: prove identity with email and password, receive an access token. */
public record LogInCommand(String email, String password) implements Command<Result<LoggedIn>> {

    @Override
    public String toString() {
        return "LogInCommand[email=" + email + ", password=******]";
    }
}
