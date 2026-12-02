package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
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
    void parsesTypedValuesIntoANewSet() {
        var working = SetEntry.parse(5, new BigDecimal("100"), new BigDecimal("8"), false).orElseThrow();
        var warmup = SetEntry.parse(10, new BigDecimal("60"), null, true).orElseThrow();

        assertThat(working.reps()).isEqualTo(Reps.of(5));
        assertThat(working.rpe()).contains(Rpe.of("8"));
        assertThat(warmup.isWarmup()).isTrue();
        assertThat(warmup.rpe()).isEmpty();
    }

    @Test
    void parsingReportsTheRpeRuleThenTheFirstInvalidValue() {
        assertThat(SetEntry.parse(5, new BigDecimal("100"), null, false))
                .isEqualTo(Result.failure(TrainingErrors.SET_RPE_REQUIRED));
        assertThat(SetEntry.parse(10, new BigDecimal("60"), new BigDecimal("5"), true))
                .isEqualTo(Result.failure(TrainingErrors.SET_WARMUP_HAS_RPE));
        assertThat(SetEntry.parse(0, new BigDecimal("-1"), new BigDecimal("8"), false))
                .isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));
        assertThat(SetEntry.parse(5, new BigDecimal("-1"), new BigDecimal("11"), false))
                .isEqualTo(Result.failure(TrainingErrors.SET_WEIGHT_INVALID));
        assertThat(SetEntry.parse(5, new BigDecimal("100"), new BigDecimal("11"), false))
                .isEqualTo(Result.failure(TrainingErrors.SET_RPE_INVALID));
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
