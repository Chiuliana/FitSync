package com.fitsync.identity.application;

import com.fitsync.identity.domain.AccessTokenIssuer;
import com.fitsync.identity.domain.RefreshToken;
import com.fitsync.identity.domain.RefreshTokenRepository;
import com.fitsync.identity.domain.User;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Hands out the pair of tokens a session is made of (FR-01, NFR-01): a 15-minute access token and a refresh
 * token. Shared by sign-in (a new family) and refresh (the next token of the same family).
 */
public final class SessionIssuer {

    private final AccessTokenIssuer accessTokens;
    private final RefreshTokenRepository refreshTokens;
    private final Clock clock;
    private final Duration refreshLifetime;

    public SessionIssuer(AccessTokenIssuer accessTokens, RefreshTokenRepository refreshTokens, Clock clock,
                         Duration refreshLifetime) {
        this.accessTokens = Objects.requireNonNull(accessTokens, "accessTokens must not be null");
        this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.refreshLifetime = Objects.requireNonNull(refreshLifetime, "refreshLifetime must not be null");
    }

    /** After the password was checked: a new family of refresh tokens. */
    LoggedIn start(User user) {
        return continueWith(user, RefreshToken.issue(user.id(), clock.instant(), refreshLifetime));
    }

    /** Exchanges a refresh token for the next one; empty when it is used, revoked or expired. */
    Optional<RefreshToken.Issued> rotate(RefreshToken token) {
        var next = token.rotate(clock.instant(), refreshLifetime);
        next.ifPresent(issued -> refreshTokens.save(token));         // the old one, now marked used
        return next;
    }

    LoggedIn continueWith(User user, RefreshToken.Issued refresh) {
        refreshTokens.save(refresh.token());
        var access = accessTokens.issue(user);
        return new LoggedIn(access.value(), access.expiresAt(), refresh.secret(), refresh.token().expiresAt());
    }

    void revokeFamilyOf(RefreshToken token) {
        refreshTokens.revokeFamily(token.familyId(), clock.instant());
    }
}
