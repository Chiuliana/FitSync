package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.domain.ActivityLevel;
import com.fitsync.identity.domain.BirthDate;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.Goal;
import com.fitsync.identity.domain.Height;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.Profile;
import com.fitsync.identity.domain.Role;
import com.fitsync.identity.domain.Sex;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** The profile adapter against a real PostgreSQL; each test is rolled back. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class JpaProfileRepositoryTest {

    @Autowired
    JpaProfileRepository profiles;

    @Autowired
    ProfileJpaRepository jpa;

    @Autowired
    JpaUserRepository users;

    @Autowired
    UserJpaRepository userJpa;

    @Autowired
    JdbcTemplate jdbc;

    private UserId existingUser() {
        var user = User.reconstitute(UserId.newId(), new Email("user-" + UUID.randomUUID() + "@example.com"), new PasswordHash("$2a$10$hash"),
                Role.CLIENT, Instant.parse("2026-12-01T10:00:00Z"), AccountStatus.ACTIVE);
        users.save(user);
        userJpa.flush();
        return user.id();
    }

    private static Profile profile(UserId userId, Goal goal) {
        return Profile.of(userId, new BirthDate(LocalDate.of(2000, 6, 15)), Sex.FEMALE, new Height(168),
                ActivityLevel.VERY_ACTIVE, goal);
    }

    @Test
    void savesAProfileAndLoadsItBackWithEveryField() {
        var userId = existingUser();

        profiles.save(profile(userId, Goal.CUT));
        jpa.flush();
        var loaded = profiles.findByUserId(userId).orElseThrow();

        assertThat(loaded.userId()).isEqualTo(userId);
        assertThat(loaded.birthDate().value()).isEqualTo(LocalDate.of(2000, 6, 15));
        assertThat(loaded.sex()).isEqualTo(Sex.FEMALE);
        assertThat(loaded.height().cm()).isEqualTo(168);
        assertThat(loaded.activityLevel()).isEqualTo(ActivityLevel.VERY_ACTIVE);
        assertThat(loaded.goal()).isEqualTo(Goal.CUT);
    }

    @Test
    void savingAgainReplacesTheRow() {
        var userId = existingUser();

        profiles.save(profile(userId, Goal.CUT));
        jpa.flush();
        profiles.save(profile(userId, Goal.BULK));
        jpa.flush();

        // Count only this user's rows: other tests share the database.
        Integer rows = jdbc.queryForObject(
                "SELECT count(*) FROM identity.profile WHERE user_id = ?", Integer.class, userId.value());
        assertThat(rows).isEqualTo(1);
        assertThat(profiles.findByUserId(userId).orElseThrow().goal()).isEqualTo(Goal.BULK);
    }

    @Test
    void aUserWithoutAProfileHasNone() {
        assertThat(profiles.findByUserId(existingUser())).isEmpty();
    }

    @Test
    void theDatabaseRefusesAProfileForAUserWhoDoesNotExist() {
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> {
            profiles.save(profile(UserId.newId(), Goal.CUT));
            jpa.flush();
        });
    }
}
