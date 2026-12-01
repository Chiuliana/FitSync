package com.fitsync.identity.application;

import com.fitsync.identity.domain.AccessToken;
import com.fitsync.identity.domain.AccessTokenIssuer;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHasher;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;

/**
 * Logs a user in (FR-01): checks the password against the stored hash and issues an access token.
 * <p>
 * Every reason to refuse (malformed email, unknown email, wrong password) returns the same
 * {@link IdentityErrors#CREDENTIALS_INVALID}, so an attacker cannot use the login form to discover
 * which email addresses have an account.
 */
public final class LogInHandler implements CommandHandler<LogInCommand, Result<LoggedIn>> {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final AccessTokenIssuer tokenIssuer;

    public LogInHandler(UserRepository users, PasswordHasher passwordHasher, AccessTokenIssuer tokenIssuer) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    @Override
    public Class<LogInCommand> commandType() {
        return LogInCommand.class;
    }

    @Override
    public Result<LoggedIn> handle(LogInCommand command) {
        if (!(Email.parse(command.email()) instanceof Result.Success<Email>(Email email))
                || command.password() == null) {
            return Result.failure(IdentityErrors.CREDENTIALS_INVALID);
        }
        var password = new Password(command.password());
        return users.findByEmail(email)
                .filter(user -> passwordHasher.matches(password, user.passwordHash()))
                .map(tokenIssuer::issue)
                .map(LogInHandler::toLoggedIn)
                .orElseGet(() -> Result.failure(IdentityErrors.CREDENTIALS_INVALID));
    }

    private static Result<LoggedIn> toLoggedIn(AccessToken token) {
        return Result.success(new LoggedIn(token.value(), token.expiresAt()));
    }
}
