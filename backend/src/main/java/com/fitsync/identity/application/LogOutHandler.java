package com.fitsync.identity.application;

import com.fitsync.identity.domain.RefreshTokenRepository;
import com.fitsync.identity.domain.RefreshTokenSecret;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;

/**
 * Signs out (FR-01): revokes the refresh token's family. It always succeeds, also for an unknown or already
 * revoked token, so signing out twice is harmless and the answer reveals nothing. The access token still works
 * until it expires (at most 15 minutes): it is not stored anywhere, and the app forgets it at once.
 */
public final class LogOutHandler implements CommandHandler<LogOutCommand, Result<LoggedOut>> {

    private final RefreshTokenRepository refreshTokens;
    private final SessionIssuer sessions;

    public LogOutHandler(RefreshTokenRepository refreshTokens, SessionIssuer sessions) {
        this.refreshTokens = refreshTokens;
        this.sessions = sessions;
    }

    @Override
    public Class<LogOutCommand> commandType() {
        return LogOutCommand.class;
    }

    @Override
    public Result<LoggedOut> handle(LogOutCommand command) {
        if (command.refreshToken() != null && !command.refreshToken().isBlank()) {
            refreshTokens.findByHash(RefreshTokenSecret.hash(command.refreshToken()))
                    .ifPresent(sessions::revokeFamilyOf);
        }
        return Result.success(new LoggedOut());
    }
}
