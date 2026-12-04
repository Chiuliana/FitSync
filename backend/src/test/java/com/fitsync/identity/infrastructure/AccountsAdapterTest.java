package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Identity's public view of accounts: a client by email, and emails by id (for Coaching). */
class AccountsAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T09:00:00Z");
    private static final User ANA = User.reconstitute(new UserId(UUID.randomUUID()), new Email("ana@example.com"),
            new PasswordHash("hash"), Role.CLIENT, NOW, AccountStatus.ACTIVE);
    private static final User MARIA = User.reconstitute(new UserId(UUID.randomUUID()), new Email("maria@coach.ro"),
            new PasswordHash("hash"), Role.COACH, NOW, AccountStatus.ACTIVE);

    private final AccountsAdapter accounts = new AccountsAdapter(new UserRepository() {
        @Override
        public Optional<User> findByEmail(Email email) {
            return List.of(ANA, MARIA).stream().filter(user -> user.email().equals(email)).findFirst();
        }

        @Override
        public List<User> findAllById(Collection<UserId> ids) {
            return List.of(ANA, MARIA).stream().filter(user -> ids.contains(user.id())).toList();
        }

        @Override
        public boolean existsByEmail(Email email) {
            return findByEmail(email).isPresent();
        }

        @Override
        public void save(User user) {
        }

        @Override
        public List<User> findAll() {
            return List.of();
        }
    });

    @Test
    void findsOnlyClientsByEmailWrittenAnyWay() {
        assertThat(accounts.findClientByEmail("  ANA@Example.com ")).hasValue(ANA.id().value());
        assertThat(accounts.findClientByEmail("maria@coach.ro")).isEmpty();                    // a coach
        assertThat(accounts.findClientByEmail("nobody@example.com")).isEmpty();
        assertThat(accounts.findClientByEmail("not an email")).isEmpty();
        assertThat(accounts.findClientByEmail(null)).isEmpty();
    }

    @Test
    void givesTheEmailsOfKnownUsers() {
        assertThat(accounts.emailsOf(List.of(ANA.id().value(), MARIA.id().value(), UUID.randomUUID())))
                .isEqualTo(Map.of(ANA.id().value(), "ana@example.com", MARIA.id().value(), "maria@coach.ro"));
    }
}
