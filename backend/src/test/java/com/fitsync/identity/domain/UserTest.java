package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class UserTest {

    private static final Email EMAIL = new Email("ana@example.com");
    private static final PasswordHash HASH = new PasswordHash("hashed");
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"CLIENT", "COACH"})
    void clientsAndCoachesCanRegisterThemselves(Role role) {
        var user = ((Result.Success<User>) User.register(EMAIL, HASH, role, NOW)).value();

        assertThat(user.email()).isEqualTo(EMAIL);
        assertThat(user.role()).isEqualTo(role);
        assertThat(user.registeredAt()).isEqualTo(NOW);
    }

    @Test
    void anAdministratorCannotRegisterThemselves() {
        assertThat(User.register(EMAIL, HASH, Role.ADMIN, NOW))
                .isEqualTo(Result.failure(IdentityErrors.ROLE_NOT_SELF_REGISTRABLE));
    }

    @Test
    void registeringRecordsAUserRegisteredEvent() {
        var user = ((Result.Success<User>) User.register(EMAIL, HASH, Role.CLIENT, NOW)).value();

        assertThat(user.pullDomainEvents())
                .containsExactly(new UserRegistered(user.id(), EMAIL, Role.CLIENT, NOW));
    }

    @Test
    void reconstitutingAnExistingUserRecordsNoEvent() {
        var user = User.reconstitute(UserId.newId(), EMAIL, HASH, Role.COACH, NOW, AccountStatus.ACTIVE);

        assertThat(user.pullDomainEvents()).isEmpty();
    }

    @Test
    void rolesAreParsedCaseInsensitivelyAndUnknownRolesAreRejected() {
        assertThat(Role.parse(" coach ")).isEqualTo(Result.success(Role.COACH));
        assertThat(Role.parse("trainer")).isEqualTo(Result.failure(IdentityErrors.ROLE_UNKNOWN));
        assertThat(Role.parse(null)).isEqualTo(Result.failure(IdentityErrors.ROLE_UNKNOWN));
    }
}
