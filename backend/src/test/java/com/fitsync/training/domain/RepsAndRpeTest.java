package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RepsAndRpeTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 8, 100})
    void acceptsRepsFromOneToOneHundred(int value) {
        assertThat(Reps.of(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void refusesZeroNegativeOrTooManyReps(int value) {
        assertThatIllegalArgumentException().isThrownBy(() -> Reps.of(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "8", "8.5", "9.5", "10"})
    void acceptsRpeFromOneToTenInHalfSteps(String value) {
        assertThat(Rpe.of(value).value()).isEqualByComparingTo(value);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.5", "10.5", "8.3", "8.25"})
    void refusesRpeOutOfRangeOrNotInHalfSteps(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> Rpe.of(value));
    }

    @Test
    void parsesTypedRepsAndRpeIntoErrorsInsteadOfExceptions() {
        assertThat(Reps.parse(8)).isEqualTo(Result.success(Reps.of(8)));
        assertThat(Reps.parse(null)).isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));
        assertThat(Reps.parse(0)).isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));
        assertThat(Reps.parse(101)).isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));

        assertThat(Rpe.parse(new BigDecimal("8.5"))).isEqualTo(Result.success(Rpe.of("8.5")));
        assertThat(Rpe.parse(null)).isEqualTo(Result.failure(TrainingErrors.SET_RPE_INVALID));
        assertThat(Rpe.parse(new BigDecimal("11"))).isEqualTo(Result.failure(TrainingErrors.SET_RPE_INVALID));
        assertThat(Rpe.parse(new BigDecimal("8.3"))).isEqualTo(Result.failure(TrainingErrors.SET_RPE_INVALID));
    }

    @Test
    void theSameRpeWrittenDifferentlyIsEqual() {
        assertThat(Rpe.of("8")).isEqualTo(Rpe.of("8.0")).isEqualTo(Rpe.of("8.00"));
        assertThat(Rpe.of("9.5")).isGreaterThan(Rpe.of("9")).hasToString("RPE 9.5");
    }
}
