package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.RefreshToken;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** The refresh token adapter against a real PostgreSQL, with the table from the Identity migration V3. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JpaRefreshTokenRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final Duration WEEK = Duration.ofDays(7);

    @Autowired
    JpaRefreshTokenRepository repository;

    @Autowired
    JpaUserRepository users;

    @Autowired
    JdbcTemplate jdbc;

    private UserId ana;

    @BeforeEach
    void anAccount() {
        ana = UserId.newId();
        users.save(User.reconstitute(ana, Email.parse("ana-" + UUID.randomUUID() + "@example.com").orElseThrow(),
                new PasswordHash("$2a$10$hash"), Role.CLIENT, NOW, AccountStatus.ACTIVE));
    }

    @Test
    void keepsATokenUnderTheHashOfItsSecretOnly() {
        var issued = RefreshToken.issue(ana, NOW, WEEK);
        repository.save(issued.token());

        var found = repository.findByHash(issued.token().tokenHash()).orElseThrow();
        assertThat(found.userId()).isEqualTo(ana);
        assertThat(found.familyId()).isEqualTo(issued.token().familyId());
        assertThat(found.expiresAt()).isEqualTo(NOW.plus(WEEK));
        assertThat(found.usedAt()).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from identity.refresh_token where token_hash = ?",
                Integer.class, issued.secret())).isZero();                             // the secret is nowhere
    }

    @Test
    void savesARotationAndRevokesOnlyTheTokensFamily() {
        var first = RefreshToken.issue(ana, NOW, WEEK).token();
        repository.save(first);
        var next = first.rotate(NOW.plusSeconds(60), WEEK).orElseThrow().token();
        repository.save(first);
        repository.save(next);
        var otherDevice = RefreshToken.issue(ana, NOW, WEEK).token();
        repository.save(otherDevice);

        repository.revokeFamily(first.familyId(), NOW.plusSeconds(120));

        assertThat(repository.findByHash(first.tokenHash()).orElseThrow().usedAt()).contains(NOW.plusSeconds(60));
        assertThat(repository.findByHash(next.tokenHash()).orElseThrow().revokedAt()).contains(NOW.plusSeconds(120));
        assertThat(repository.findByHash(otherDevice.tokenHash()).orElseThrow().revokedAt()).isEmpty();
    }
}
