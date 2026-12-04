package com.fitsync.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.application.IdentityFakes.FakePasswordHasher;
import com.fitsync.identity.application.IdentityFakes.FakeTokenIssuer;
import com.fitsync.identity.application.IdentityFakes.InMemoryRefreshTokenRepository;
import com.fitsync.identity.application.IdentityFakes.InMemoryUserRepository;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.RefreshTokenSecret;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogInHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final FakePasswordHasher hasher = new FakePasswordHasher();
    private final InMemoryRefreshTokenRepository refreshTokens = new InMemoryRefreshTokenRepository();
    private final SessionIssuer sessions = new SessionIssuer(new FakeTokenIssuer(), refreshTokens,
            Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofDays(7));
    private final LogInHandler handler = new LogInHandler(users, hasher, sessions);

    @BeforeEach
    void anExistingClient() {
        new RegisterUserHandler(users, hasher, event -> { }, Clock.systemUTC())
                .handle(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT"));
    }

    @Test
    void startsASessionForTheRightPassword() {
        var result = handler.handle(new LogInCommand("Ana@Example.com", "gym-2026"));

        var loggedIn = ((Result.Success<LoggedIn>) result).value();
        assertThat(loggedIn.accessToken()).isEqualTo("token-for-ana@example.com");
        assertThat(loggedIn.expiresAt()).isEqualTo(FakeTokenIssuer.EXPIRES_AT);
        assertThat(loggedIn.refreshExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(refreshTokens.tokens).hasSize(1)                          // only the hash is kept
                .containsKey(RefreshTokenSecret.hash(loggedIn.refreshToken()))
                .doesNotContainKey(loggedIn.refreshToken());
    }

    @Test
    void storesNoRefreshTokenWhenTheSignInIsRefused() {
        handler.handle(new LogInCommand("ana@example.com", "wrong-pass"));

        assertThat(refreshTokens.tokens).isEmpty();
    }

    @Test
    void refusesAWrongPassword() {
        assertThat(handler.handle(new LogInCommand("ana@example.com", "wrong-pass")))
                .isEqualTo(Result.failure(IdentityErrors.CREDENTIALS_INVALID));
    }

    @Test
    void givesTheSameAnswerForAnUnknownEmailSoAccountsCannotBeDiscovered() {
        assertThat(handler.handle(new LogInCommand("nobody@example.com", "gym-2026")))
                .isEqualTo(Result.failure(IdentityErrors.CREDENTIALS_INVALID));
        assertThat(handler.handle(new LogInCommand("not-an-email", "gym-2026")))
                .isEqualTo(Result.failure(IdentityErrors.CREDENTIALS_INVALID));
        assertThat(handler.handle(new LogInCommand("ana@example.com", null)))
                .isEqualTo(Result.failure(IdentityErrors.CREDENTIALS_INVALID));
    }

    @Test
    void neverPrintsTheTokenOrThePasswordInLogs() {
        assertThat(new LogInCommand("ana@example.com", "gym-2026").toString()).doesNotContain("gym-2026");
        assertThat(new LoggedIn("secret-token", FakeTokenIssuer.EXPIRES_AT, "secret-refresh", NOW).toString())
                .doesNotContain("secret-token").doesNotContain("secret-refresh");
    }
}
