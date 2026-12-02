package com.fitsync.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.application.IdentityFakes.FakePasswordHasher;
import com.fitsync.identity.application.IdentityFakes.FakeTokenIssuer;
import com.fitsync.identity.application.IdentityFakes.InMemoryUserRepository;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogInHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final FakePasswordHasher hasher = new FakePasswordHasher();
    private final LogInHandler handler = new LogInHandler(users, hasher, new FakeTokenIssuer());

    @BeforeEach
    void anExistingClient() {
        new RegisterUserHandler(users, hasher, event -> { }, Clock.systemUTC())
                .handle(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT"));
    }

    @Test
    void issuesATokenForTheRightPassword() {
        var result = handler.handle(new LogInCommand("Ana@Example.com", "gym-2026"));

        assertThat(result).isEqualTo(Result.success(
                new LoggedIn("token-for-ana@example.com", FakeTokenIssuer.EXPIRES_AT)));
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
        assertThat(new LoggedIn("secret-token", FakeTokenIssuer.EXPIRES_AT).toString()).doesNotContain("secret-token");
    }
}
