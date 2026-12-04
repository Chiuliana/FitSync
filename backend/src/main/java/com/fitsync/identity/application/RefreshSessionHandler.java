package com.fitsync.identity.application;

import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.RefreshTokenRepository;
import com.fitsync.identity.domain.RefreshTokenSecret;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.util.List;

/**
 * Renews a session (FR-01, NFR-01): finds the refresh token by the hash of its secret, rotates it and issues a
 * new access token. Unknown, expired and revoked tokens all get {@link IdentityErrors#REFRESH_TOKEN_INVALID}; a
 * token that was already used revokes its whole family ({@link RefreshOutcome.ReuseDetected}).
 */
public final class RefreshSessionHandler implements CommandHandler<RefreshSessionCommand, Result<RefreshOutcome>> {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final SessionIssuer sessions;

    public RefreshSessionHandler(UserRepository users, RefreshTokenRepository refreshTokens, SessionIssuer sessions) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.sessions = sessions;
    }

    @Override
    public Class<RefreshSessionCommand> commandType() {
        return RefreshSessionCommand.class;
    }

    @Override
    public Result<RefreshOutcome> handle(RefreshSessionCommand command) {
        if (command.refreshToken() == null || command.refreshToken().isBlank()) {
            return Result.failure(IdentityErrors.REFRESH_TOKEN_INVALID);
        }
        var found = refreshTokens.findByHash(RefreshTokenSecret.hash(command.refreshToken()));
        if (found.isEmpty()) {
            return Result.failure(IdentityErrors.REFRESH_TOKEN_INVALID);
        }
        var token = found.get();
        if (token.wasUsed()) {
            sessions.revokeFamilyOf(token);
            return Result.success(new RefreshOutcome.ReuseDetected(IdentityErrors.REFRESH_TOKEN_INVALID));
        }
        var user = users.findAllById(List.of(token.userId())).stream().filter(User::isActive).findFirst();
        var next = user.flatMap(account -> sessions.rotate(token));
        if (user.isEmpty() || next.isEmpty()) {
            return Result.failure(IdentityErrors.REFRESH_TOKEN_INVALID);
        }
        return Result.success(new RefreshOutcome.Renewed(sessions.continueWith(user.get(), next.get())));
    }
}
