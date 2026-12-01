package com.fitsync.identity.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;

/**
 * Use case FR-01/FR-02: create an account. Plain strings, because the web layer may not use domain types;
 * the handler turns them into {@code Email}, {@code Password} and {@code Role}.
 */
public record RegisterUserCommand(String email, String password, String role)
        implements Command<Result<RegisteredUser>> {

    @Override
    public String toString() {
        return "RegisterUserCommand[email=" + email + ", password=******, role=" + role + "]";
    }
}
