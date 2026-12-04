package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * The JPA adapter against a real PostgreSQL, with the table created by the Identity Flyway migration.
 * {@code @Transactional} rolls each test back, so tests do not see each other's data.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JpaUserRepositoryTest {

    // Microsecond precision: PostgreSQL stores timestamps in microseconds.
    private static final Instant REGISTERED_AT = Instant.parse("2026-12-01T10:00:00.123456Z");

    @Autowired
    JpaUserRepository repository;

    @Autowired
    UserJpaRepository jpa;

    @Autowired
    JdbcTemplate jdbc;

    private static User user(String email, Role role) {
        return User.reconstitute(UserId.newId(), new Email(email), new PasswordHash("$2a$10$hash"), role, REGISTERED_AT, AccountStatus.ACTIVE);
    }

    @Test
    void savesAUserAndLoadsItBackWithEveryField() {
        var ana = user("ana@example.com", Role.COACH);

        repository.save(ana);
        jpa.flush();
        var loaded = repository.findByEmail(new Email("ana@example.com")).orElseThrow();

        assertThat(loaded).isEqualTo(ana); // same id
        assertThat(loaded.email()).isEqualTo(ana.email());
        assertThat(loaded.passwordHash()).isEqualTo(ana.passwordHash());
        assertThat(loaded.role()).isEqualTo(Role.COACH);
        assertThat(loaded.registeredAt()).isEqualTo(REGISTERED_AT);
    }

    @Test
    void reportsWhetherAnEmailIsTaken() {
        repository.save(user("ana@example.com", Role.CLIENT));
        jpa.flush();

        assertThat(repository.existsByEmail(new Email("ana@example.com"))).isTrue();
        assertThat(repository.existsByEmail(new Email("bob@example.com"))).isFalse();
        assertThat(repository.findByEmail(new Email("bob@example.com"))).isEmpty();
    }

    @Test
    void theDatabaseRefusesTwoAccountsWithTheSameEmail() {
        repository.save(user("ana@example.com", Role.CLIENT));
        jpa.flush();

        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> {
            repository.save(user("ana@example.com", Role.COACH));
            jpa.flush();
        });
    }

    @Test
    void theTablesLiveInTheIdentitySchemaWithItsOwnMigrationHistory() {
        Integer tables = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'identity' AND table_name IN ('user_account', 'profile', 'refresh_token')",
                Integer.class);
        String version = jdbc.queryForObject(
                "SELECT max(version) FROM identity.flyway_schema_history WHERE type = 'SQL' AND success", String.class);

        assertThat(tables).isEqualTo(3);
        assertThat(version).isEqualTo("4");
    }
}
