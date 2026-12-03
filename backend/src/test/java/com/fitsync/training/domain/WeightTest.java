package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WeightTest {

    @Test
    void theSameWeightWrittenDifferentlyIsEqual() {
        assertThat(Weight.of("2.5")).isEqualTo(Weight.of("2.50")).isEqualTo(new Weight(new BigDecimal("2.500")));
        assertThat(Weight.of("2.5").kg()).isEqualByComparingTo("2.50").hasToString("2.50");
    }

    @Test
    void comparesWeights() {
        assertThat(Weight.of("62.5")).isGreaterThan(Weight.of("60"));
        assertThat(Weight.of("0").isPositive()).isFalse();
        assertThat(Weight.of("1.25").isPositive()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1000.01", "60.125"})
    void refusesANegativeTooHeavyOrTooPreciseWeight(String kg) {
        assertThatIllegalArgumentException().isThrownBy(() -> Weight.of(kg));
    }

    @Test
    void knowsWhetherAStepCanReachIt() {
        assertThat(Weight.of("102.5").isMultipleOf(Weight.of("2.5"))).isTrue();
        assertThat(Weight.of("0").isMultipleOf(Weight.of("2.5"))).isTrue();
        assertThat(Weight.of("101").isMultipleOf(Weight.of("2.5"))).isFalse();
        assertThat(Weight.of("7").isMultipleOf(Weight.of("1"))).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> Weight.of("10").isMultipleOf(Weight.of("0")));
    }

    @Test
    void parsesATypedWeightIntoAnErrorInsteadOfAnException() {
        assertThat(Weight.parse(new BigDecimal("102.5"))).isEqualTo(Result.success(Weight.of("102.5")));
        for (String bad : new String[] {"-1", "1000.01", "60.125"}) {
            assertThat(Weight.parse(new BigDecimal(bad))).isEqualTo(Result.failure(TrainingErrors.SET_WEIGHT_INVALID));
        }
        assertThat(Weight.parse(null)).isEqualTo(Result.failure(TrainingErrors.SET_WEIGHT_INVALID));
    }

    @Test
    void printsInKilograms() {
        assertThat(Weight.of("60")).hasToString("60.00 kg");
    }

    @Test
    void multipliesAndRoundsToAWholeNumberOfSteps() {
        var step = Weight.of("2.5");

        assertThat(Weight.of("102.5").timesInSteps(new BigDecimal("0.9"), step, RoundingMode.DOWN))
                .isEqualTo(Weight.of("90"));      // 92.25 kg cannot be loaded: down to 90
        assertThat(Weight.of("100").timesInSteps(new BigDecimal("1.08"), step, RoundingMode.UP))
                .isEqualTo(Weight.of("110"));     // 108 kg cannot be loaded: up to 110
        assertThat(Weight.of("2.5").roundedToSteps(Weight.of("5"), RoundingMode.UP)).isEqualTo(Weight.of("5"));
        assertThat(Weight.of("100").plus(Weight.of("2.5"))).isEqualTo(Weight.of("102.5"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Weight.of("100").roundedToSteps(Weight.of("0"), RoundingMode.UP));
    }
}
