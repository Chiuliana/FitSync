package com.fitsync.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.application.IdentityFakes.FakePasswordHasher;
import com.fitsync.identity.application.IdentityFakes.InMemoryUserRepository;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.UserRegistered;
import com.fitsync.sharedkernel.DomainEvent;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegisterUserHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final List<DomainEvent> dispatched = new ArrayList<>();
    private final DomainEventDispatcher events = dispatched::add;
    private final RegisterUserHandler handler = new RegisterUserHandler(
            users, new FakePasswordHasher(), events, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void registersAClientWithAHashedPasswordAndAnnouncesIt() {
        var result = handler.handle(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT"));

        var registered = ((Result.Success<RegisteredUser>) result).value();
        assertThat(registered.email()).isEqualTo("ana@example.com");
        assertThat(registered.role()).isEqualTo("CLIENT");

        var saved = users.findByEmail(new Email("ana@example.com")).orElseThrow();
        assertThat(saved.id().value()).isEqualTo(registered.userId());
        assertThat(saved.passwordHash().value()).isEqualTo("hashed:gym-2026").isNotEqualTo("gym-2026");
        assertThat(saved.registeredAt()).isEqualTo(NOW);

        assertThat(dispatched).singleElement().isInstanceOf(UserRegistered.class);
    }

    @Test
    void normalisesTheEmailBeforeSaving() {
        handler.handle(new RegisterUserCommand("  Ana@Example.COM ", "gym-2026", "coach"));

        assertThat(users.existsByEmail(new Email("ana@example.com"))).isTrue();
    }

    @Test
    void refusesASecondAccountWithTheSameEmailInAnyCase() {
        handler.handle(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT"));
        dispatched.clear();

        var second = handler.handle(new RegisterUserCommand("ANA@example.com", "other-pass", "COACH"));

        assertThat(second).isEqualTo(Result.failure(IdentityErrors.EMAIL_TAKEN));
        assertThat(users.users).hasSize(1);
        assertThat(dispatched).isEmpty();
    }

    @Test
    void stopsAtTheFirstInvalidField() {
        assertThat(handler.handle(new RegisterUserCommand("not-an-email", "short", "nobody")))
                .isEqualTo(Result.failure(IdentityErrors.EMAIL_INVALID));
        assertThat(handler.handle(new RegisterUserCommand("ana@example.com", "short", "nobody")))
                .isEqualTo(Result.failure(IdentityErrors.PASSWORD_TOO_SHORT));
        assertThat(handler.handle(new RegisterUserCommand("ana@example.com", "gym-2026", "nobody")))
                .isEqualTo(Result.failure(IdentityErrors.ROLE_UNKNOWN));
        assertThat(users.users).isEmpty();
    }

    @Test
    void refusesSelfRegistrationAsAdministrator() {
        var result = handler.handle(new RegisterUserCommand("boss@example.com", "gym-2026", "ADMIN"));

        assertThat(result).isEqualTo(Result.failure(IdentityErrors.ROLE_NOT_SELF_REGISTRABLE));
        assertThat(users.users).isEmpty();
        assertThat(dispatched).isEmpty();
    }

    @Test
    void neverPrintsThePasswordWhenTheCommandIsLogged() {
        assertThat(new RegisterUserCommand("ana@example.com", "gym-2026", "CLIENT").toString())
                .doesNotContain("gym-2026");
    }
}
