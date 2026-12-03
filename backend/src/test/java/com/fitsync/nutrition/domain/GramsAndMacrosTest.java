package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** FR-10, FR-11: the amounts and the arithmetic the recipes are built on. */
class GramsAndMacrosTest {

    @Test
    void gramsAreExactPositiveAndBounded() {
        assertThat(Grams.of("40.5")).isEqualTo(Grams.of("40.50"));
        assertThat(Grams.of("40")).isLessThan(Grams.of("40.01"));
        assertThat(Grams.of("40")).hasToString("40.00 g");
        assertThatIllegalArgumentException().isThrownBy(() -> Grams.of("0"));
        assertThatIllegalArgumentException().isThrownBy(() -> Grams.of("10000.01"));
        assertThatIllegalArgumentException().isThrownBy(() -> Grams.of("1.005"));
    }

    @Test
    void gramsTypedByAClientGiveAnErrorInsteadOfAnException() {
        assertThat(Grams.parse(new BigDecimal("150"))).isEqualTo(Result.success(Grams.of("150")));
        assertThat(Grams.parse(null)).isEqualTo(Result.failure(NutritionErrors.GRAMS_INVALID));
        assertThat(Grams.parse(new BigDecimal("-5"))).isEqualTo(Result.failure(NutritionErrors.GRAMS_INVALID));
        assertThat(Grams.parse(new BigDecimal("15000"))).isEqualTo(Result.failure(NutritionErrors.GRAMS_INVALID));
    }

    @Test
    void macrosAddUp() {
        assertThat(Macros.of("100", "10", "5", "2").plus(Macros.of("0.1", "0.2", "0", "0")))
                .isEqualTo(Macros.of("100.1", "10.2", "5", "2"));
        assertThat(Macros.ZERO.plus(Macros.of("1", "1", "1", "1"))).isEqualTo(Macros.of("1", "1", "1", "1"));
    }

    @Test
    void macrosScaleAndRoundHalfUpToTwoDecimals() {
        // 13.2 × 0.333 = 4.3956 → 4.40; 0.3 × 0.333 = 0.0999 → 0.10
        assertThat(Macros.of("379", "13.2", "67.7", "0.3").times(new BigDecimal("0.333")))
                .isEqualTo(Macros.of("126.21", "4.4", "22.54", "0.1"));
        assertThat(Macros.of("379", "13.2", "67.7", "6.5").times(BigDecimal.ZERO)).isEqualTo(Macros.ZERO);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Macros.of("1", "1", "1", "1").times(new BigDecimal("-1")));
    }
}
