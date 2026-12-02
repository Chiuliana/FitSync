package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class SetEntryTest {

    @Test
    void aWorkingSetKeepsItsValuesAndHasAnRpe() {
        var set = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));

        assertThat(set.reps()).isEqualTo(Reps.of(5));
        assertThat(set.weight()).isEqualTo(Weight.of("100"));
        assertThat(set.rpe()).contains(Rpe.of("8"));
        assertThat(set.isWarmup()).isFalse();
    }

    @Test
    void aWarmupSetHasNoRpe() {
        var set = SetEntry.warmup(Reps.of(10), Weight.of("60"));

        assertThat(set.isWarmup()).isTrue();
        assertThat(set.rpe()).isEmpty();
    }

    @Test
    void eachNewSetGetsItsOwnId() {
        var first = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));
        var second = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));

        assertThat(first).isNotEqualTo(second);   // same values, different sets
    }

    @Test
    void aSetLoadedFromTheDatabaseKeepsItsId() {
        var id = SetEntryId.newId();

        var set = SetEntry.reconstitute(id, Reps.of(5), Weight.of("100"), Rpe.of("8"), false);

        assertThat(set.id()).isEqualTo(id);
    }

    @Test
    void aWorkingSetWithoutRpeOrAWarmupWithRpeIsRefused() {
        var id = SetEntryId.newId();

        assertThatIllegalArgumentException()
                .isThrownBy(() -> SetEntry.reconstitute(id, Reps.of(5), Weight.of("100"), null, false));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SetEntry.reconstitute(id, Reps.of(10), Weight.of("60"), Rpe.of("5"), true));
    }
}
