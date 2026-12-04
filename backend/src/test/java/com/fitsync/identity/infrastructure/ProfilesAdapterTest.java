package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.AccountStatus;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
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
import org.springframework.transaction.annotation.Transactional;

/** Identity's public {@link Profiles} contract against a real PostgreSQL (FR-03); each test is rolled back. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ProfilesAdapterTest {

    @Autowired
    Profiles contract;

    @Autowired
    JpaUserRepository users;

    @Autowired
    JpaProfileRepository profiles;

    @Test
    void givesOtherModulesTheProfileInPlainTypes() {
        var user = User.reconstitute(UserId.newId(), new Email("user-" + UUID.randomUUID() + "@example.com"),
                new PasswordHash("$2a$10$hash"), Role.CLIENT, Instant.parse("2026-12-01T10:00:00Z"), AccountStatus.ACTIVE);
        users.save(user);
        profiles.save(Profile.of(user.id(), new BirthDate(LocalDate.of(2000, 6, 15)), Sex.FEMALE, new Height(168),
                ActivityLevel.VERY_ACTIVE, Goal.CUT));

        assertThat(contract.find(user.id().value())).hasValue(new ClientProfile(user.id().value(),
                LocalDate.of(2000, 6, 15), "FEMALE", 168, "VERY_ACTIVE", "CUT"));
    }

    @Test
    void aUserWithoutAProfileHasNone() {
        assertThat(contract.find(UUID.randomUUID())).isEmpty();
    }
}
