package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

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
    void theSameRpeWrittenDifferentlyIsEqual() {
        assertThat(Rpe.of("8")).isEqualTo(Rpe.of("8.0")).isEqualTo(Rpe.of("8.00"));
        assertThat(Rpe.of("9.5")).isGreaterThan(Rpe.of("9")).hasToString("RPE 9.5");
    }
}
