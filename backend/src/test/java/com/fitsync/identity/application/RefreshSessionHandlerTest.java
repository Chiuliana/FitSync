package com.fitsync.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.application.IdentityFakes.FakePasswordHasher;
import com.fitsync.identity.application.IdentityFakes.FakeTokenIssuer;
import com.fitsync.identity.application.IdentityFakes.InMemoryRefreshTokenRepository;
import com.fitsync.identity.application.IdentityFakes.InMemoryUserRepository;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Refreshing and ending a session (FR-01, NFR-01), in plain Java with a clock the test moves forward. */
class RefreshSessionHandlerTest {

    private final SettableClock clock = new SettableClock(Instant.parse("2026-12-04T10:00:00Z"));
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryRefreshTokenRepository refreshTokens = new InMemoryRefreshTokenRepository();
    private final SessionIssuer sessions = new SessionIssuer(new FakeTokenIssuer(), refreshTokens, clock,
            Duration.ofDays(7));
    private final RefreshSessionHandler refresh = new RefreshSessionHandler(users, refreshTokens, sessions);
    private final LogOutHandler logOut = new LogOutHandler(refreshTokens, sessions);
    private LoggedIn signedIn;

    @BeforeEach
    void anaSignsIn() {
        var hasher = new FakePasswordHasher();
        new RegisterUserHandler(users, hasher, event -> { }, clock)
                .handle(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT"));
        signedIn = ((Result.Success<LoggedIn>) new LogInHandler(users, hasher, sessions)
                .handle(new LogInCommand("ana@example.com", "gym-2026"))).value();
    }

    private Result<RefreshOutcome> refreshWith(String token) {
        return refresh.handle(new RefreshSessionCommand(token));
    }

    private LoggedIn renewed(Result<RefreshOutcome> result) {
        return ((RefreshOutcome.Renewed) ((Result.Success<RefreshOutcome>) result).value()).session();
    }

    @Test
    void aRefreshGivesANewAccessTokenAndTheNextRefreshToken() {
        clock.advance(Duration.ofMinutes(20));                         // the access token has run out

        var session = renewed(refreshWith(signedIn.refreshToken()));

        assertThat(session.accessToken()).isEqualTo("token-for-ana@example.com");
        assertThat(session.refreshToken()).isNotEqualTo(signedIn.refreshToken());
        assertThat(session.refreshExpiresAt()).isEqualTo(clock.instant().plus(Duration.ofDays(7)));
        assertThat(renewed(refreshWith(session.refreshToken())).refreshToken())   // and so on, again and again
                .isNotEqualTo(session.refreshToken());
    }

    @Test
    void aReusedTokenRevokesTheWholeFamily() {
        var next = renewed(refreshWith(signedIn.refreshToken()));

        var reuse = refreshWith(signedIn.refreshToken());             // somebody copied the first token

        assertThat(reuse).isEqualTo(Result.success(
                new RefreshOutcome.ReuseDetected(IdentityErrors.REFRESH_TOKEN_INVALID)));
        assertThat(refreshWith(next.refreshToken()))                  // the newest token stops working too
                .isEqualTo(Result.failure(IdentityErrors.REFRESH_TOKEN_INVALID));
    }

    @Test
    void refusesAnExpiredUnknownOrMissingTokenWithTheSameError() {
        var refused = Result.<RefreshOutcome>failure(IdentityErrors.REFRESH_TOKEN_INVALID);
        assertThat(refreshWith("not-a-token")).isEqualTo(refused);
        assertThat(refreshWith("  ")).isEqualTo(refused);
        assertThat(refreshWith(null)).isEqualTo(refused);

        clock.advance(Duration.ofDays(7));
        assertThat(refreshWith(signedIn.refreshToken())).isEqualTo(refused);
    }

    @Test
    void signingOutEndsTheSessionAndCanBeDoneTwice() {
        var next = renewed(refreshWith(signedIn.refreshToken()));

        assertThat(logOut.handle(new LogOutCommand(next.refreshToken()))).isEqualTo(Result.success(new LoggedOut()));
        assertThat(logOut.handle(new LogOutCommand(next.refreshToken()))).isEqualTo(Result.success(new LoggedOut()));
        assertThat(logOut.handle(new LogOutCommand("unknown"))).isEqualTo(Result.success(new LoggedOut()));

        assertThat(refreshWith(next.refreshToken()))
                .isEqualTo(Result.failure(IdentityErrors.REFRESH_TOKEN_INVALID));
    }

    @Test
    void anotherSignInIsASeparateSession() {
        var phone = signedIn;
        var laptop = ((Result.Success<LoggedIn>) new LogInHandler(users, new FakePasswordHasher(), sessions)
                .handle(new LogInCommand("ana@example.com", "gym-2026"))).value();

        logOut.handle(new LogOutCommand(laptop.refreshToken()));

        assertThat(refreshWith(phone.refreshToken())).isInstanceOf(Result.Success.class);   // still signed in
    }

    /** A clock the test can move forward. */
    private static final class SettableClock extends Clock {
        private Instant now;

        SettableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
