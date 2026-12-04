package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-20: one level per kind of data, everything private by default (NFR-02). */
class PrivacySettingsTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());

    @Test
    void aNewClientSharesNothing() {
        var settings = PrivacySettings.defaultsFor(ANA);

        assertThat(settings.userId()).isEqualTo(ANA);
        assertThat(settings.id()).isEqualTo(ANA);                      // one set of settings per client
        for (DataType type : DataType.values()) {
            assertThat(settings.visibilityOf(type)).isEqualTo(Visibility.PRIVATE);
        }
        assertThat(PrivacySettings.DEFAULT).isEqualTo(Visibility.PRIVATE);
    }

    @Test
    void eachKindOfDataHasItsOwnLevel() {
        var settings = PrivacySettings.defaultsFor(ANA);

        settings.change(DataType.WEIGHT, Visibility.FRIENDS);
        settings.change(DataType.WORKOUTS, Visibility.PUBLIC);

        assertThat(settings.levels()).containsExactly(
                Map.entry(DataType.WEIGHT, Visibility.FRIENDS),
                Map.entry(DataType.PHOTOS, Visibility.PRIVATE),
                Map.entry(DataType.WORKOUTS, Visibility.PUBLIC),
                Map.entry(DataType.NUTRITION, Visibility.PRIVATE));
    }

    @Test
    void storedSettingsGetTheDefaultForWhatWasNeverStored() {
        var settings = PrivacySettings.reconstitute(ANA, Map.of(DataType.NUTRITION, Visibility.COACH));

        assertThat(settings.visibilityOf(DataType.NUTRITION)).isEqualTo(Visibility.COACH);
        assertThat(settings.visibilityOf(DataType.WEIGHT)).isEqualTo(Visibility.PRIVATE);
    }

    @Test
    void theLevelsCannotBeChangedFromOutside() {
        var settings = PrivacySettings.defaultsFor(ANA);
        var levels = settings.levels();

        assertThatThrownBy(() -> levels.put(DataType.WEIGHT, Visibility.PUBLIC))
                .isInstanceOf(UnsupportedOperationException.class);
        settings.change(DataType.WEIGHT, Visibility.PUBLIC);
        assertThat(levels.get(DataType.WEIGHT)).isEqualTo(Visibility.PRIVATE);      // a copy, not a window
    }

    @Test
    void everythingMustBeGiven() {
        var settings = PrivacySettings.defaultsFor(ANA);

        assertThatNullPointerException().isThrownBy(() -> PrivacySettings.defaultsFor(null));
        assertThatNullPointerException().isThrownBy(() -> settings.change(null, Visibility.PUBLIC));
        assertThatNullPointerException().isThrownBy(() -> settings.change(DataType.WEIGHT, null));
        assertThatNullPointerException().isThrownBy(() -> settings.visibilityOf(null));
    }

    @Test
    void theLevelsGoFromTheSmallestAudienceToTheLargest() {
        assertThat(Visibility.values())
                .containsExactly(Visibility.PRIVATE, Visibility.COACH, Visibility.FRIENDS, Visibility.PUBLIC);
    }
}
