package com.fitsync.social.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.social.domain.DataType;
import com.fitsync.social.domain.PrivacySettings;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.Visibility;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Privacy settings against a real PostgreSQL (FR-20). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaPrivacySettingsRepositoryTest {

    @Autowired
    JpaPrivacySettingsRepository settings;

    @Autowired
    PrivacySettingJpaRepository rows;

    private final UserId ana = new UserId(UUID.randomUUID());

    @Test
    void aClientWithNothingStoredGetsTheDefaults() {
        var found = settings.findByUser(ana);

        assertThat(found.userId()).isEqualTo(ana);
        assertThat(found.levels()).containsOnlyKeys(DataType.values()).allSatisfy((type, level) ->
                assertThat(level).isEqualTo(Visibility.PRIVATE));
    }

    @Test
    void savesAndChangesTheLevelsInPlace() {
        var mine = PrivacySettings.defaultsFor(ana);
        mine.change(DataType.WEIGHT, Visibility.FRIENDS);
        settings.save(mine);

        mine.change(DataType.WEIGHT, Visibility.COACH);
        mine.change(DataType.PHOTOS, Visibility.PUBLIC);
        settings.save(mine);

        var found = settings.findByUser(ana);
        assertThat(found.visibilityOf(DataType.WEIGHT)).isEqualTo(Visibility.COACH);
        assertThat(found.visibilityOf(DataType.PHOTOS)).isEqualTo(Visibility.PUBLIC);
        assertThat(found.visibilityOf(DataType.WORKOUTS)).isEqualTo(Visibility.PRIVATE);
        assertThat(rows.findByUserId(ana.value())).hasSize(DataType.values().length);   // one row per kind, no copies
    }

    @Test
    void eachClientHasTheirOwnRows() {
        var dan = new UserId(UUID.randomUUID());
        var his = PrivacySettings.defaultsFor(dan);
        his.change(DataType.NUTRITION, Visibility.PUBLIC);
        settings.save(his);

        assertThat(settings.findByUser(ana).visibilityOf(DataType.NUTRITION)).isEqualTo(Visibility.PRIVATE);
        assertThat(settings.findByUser(dan).visibilityOf(DataType.NUTRITION)).isEqualTo(Visibility.PUBLIC);
    }
}
