package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Strategy pattern (pattern 10), FR-12: three interchangeable BMR formulas behind one interface, and the context that
 * uses them without knowing which one it has. Every expected number is worked out by hand in the comments.
 */
class BmrFormulaTest {

    /** Ana: female, 30 years, 165 cm, 60 kg, 25 % body fat. */
    private static final BodyStats ANA = BodyStats.of(Sex.FEMALE, 30, 165, "60").withBodyFat("25");
    /** Ion: male, 25 years, 180 cm, 80 kg, 15 % body fat. */
    private static final BodyStats ION = BodyStats.of(Sex.MALE, 25, 180, "80").withBodyFat("15");

    // --- the concrete strategies

    @Test
    void mifflinStJeor() {
        // Ana: 10 × 60 + 6.25 × 165 − 5 × 30 − 161 = 600 + 1031.25 − 150 − 161 = 1320.25
        assertBmr(new MifflinStJeor(), ANA, "1320.25");
        // Ion: 10 × 80 + 6.25 × 180 − 5 × 25 + 5 = 800 + 1125 − 125 + 5 = 1805
        assertBmr(new MifflinStJeor(), ION, "1805");
    }

    @Test
    void harrisBenedict() {
        // Ana: 447.593 + 9.247 × 60 + 3.098 × 165 − 4.330 × 30 = 447.593 + 554.82 + 511.17 − 129.9 = 1383.683
        assertBmr(new HarrisBenedict(), ANA, "1383.683");
        // Ion: 88.362 + 13.397 × 80 + 4.799 × 180 − 5.677 × 25 = 88.362 + 1071.76 + 863.82 − 141.925 = 1882.017
        assertBmr(new HarrisBenedict(), ION, "1882.017");
    }

    @Test
    void katchMcArdle() {
        // Ana: lean mass 60 × 0.75 = 45 kg; 370 + 21.6 × 45 = 370 + 972 = 1342
        assertBmr(new KatchMcArdle(), ANA, "1342");
        // Ion: lean mass 80 × 0.85 = 68 kg; 370 + 21.6 × 68 = 370 + 1468.8 = 1838.8
        assertBmr(new KatchMcArdle(), ION, "1838.8");
    }

    @Test
    void katchMcArdleLooksOnlyAtLeanMass() {
        // Same weight and fat, different sex, age and height: the same BMR.
        var other = new BodyStats(Sex.MALE, 70, 200, new BigDecimal("60"), ANA.bodyFatPercent());
        assertThat(new KatchMcArdle().bmr(other)).isEqualTo(new KatchMcArdle().bmr(ANA));
    }

    @Test
    void katchMcArdleRefusesToGuessWithoutABodyFatMeasurement() {
        assertThat(new KatchMcArdle().bmr(BodyStats.of(Sex.FEMALE, 30, 165, "60")))
                .isEqualTo(Result.failure(NutritionErrors.BODY_FAT_REQUIRED));
        assertThat(EnergyExpenditure.of(new KatchMcArdle(), BodyStats.of(Sex.FEMALE, 30, 165, "60"),
                ActivityLevel.MODERATE)).isEqualTo(Result.failure(NutritionErrors.BODY_FAT_REQUIRED));
    }

    // --- the context

    @Test
    void theContextWorksWithAnyFormulaWithoutKnowingWhichOne() {
        // The essence of Strategy: one loop, one call, three formulas; no "if Katch ... else if Harris ...".
        //                MIFFLIN_ST_JEOR          HARRIS_BENEDICT            KATCH_MCARDLE
        // BMR            1320.25 → 1320           1383.683 → 1384            1342
        // TDEE (× 1.55)  2046.3875 → 2046         2144.70865 → 2145          2080.1 → 2080
        var results = Arrays.stream(BmrFormulaType.values())
                .map(type -> EnergyExpenditure.of(type.formula(), ANA, ActivityLevel.MODERATE).orElseThrow())
                .toList();

        assertThat(results).containsExactly(
                new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 2046),
                new EnergyExpenditure(BmrFormulaType.HARRIS_BENEDICT, 1384, 2145),
                new EnergyExpenditure(BmrFormulaType.KATCH_MCARDLE, 1342, 2080));
    }

    @Test
    void theTdeeIsTheBmrTimesTheActivityLevel() {
        // Ion, ACTIVE (× 1.725):
        //   Mifflin  1805 × 1.725 = 3113.625 → 3114
        //   Harris   1882.017 × 1.725 = 3246.479... → 3246
        //   Katch    1838.8 × 1.725 = 3171.93 → 3172
        assertThat(tdee(new MifflinStJeor(), ION, ActivityLevel.ACTIVE)).isEqualTo(3114);
        assertThat(tdee(new HarrisBenedict(), ION, ActivityLevel.ACTIVE)).isEqualTo(3246);
        assertThat(tdee(new KatchMcArdle(), ION, ActivityLevel.ACTIVE)).isEqualTo(3172);
        // The same body, from sitting all day to training hard every day: 1805 × 1.2 = 2166 ... 1805 × 1.9 = 3429.5 → 3430
        assertThat(tdee(new MifflinStJeor(), ION, ActivityLevel.SEDENTARY)).isEqualTo(2166);
        assertThat(tdee(new MifflinStJeor(), ION, ActivityLevel.VERY_ACTIVE)).isEqualTo(3430);
    }

    @Test
    void roundingHappensOnlyAtTheEnd() {
        // 80.05 kg: BMR = 800.5 + 1125 − 125 + 5 = 1805.5 → shown as 1806.
        // TDEE = 1805.5 × 1.9 = 3430.45 → 3430; rounding the BMR first would give 1806 × 1.9 = 3431.4 → 3431.
        var result = EnergyExpenditure.of(new MifflinStJeor(), BodyStats.of(Sex.MALE, 25, 180, "80.05"),
                ActivityLevel.VERY_ACTIVE).orElseThrow();

        assertThat(result.bmrKcal()).isEqualTo(1806);
        assertThat(result.tdeeKcal()).isEqualTo(3430);
    }

    @Test
    void aNewFormulaIsANewClassAndTheContextDoesNotChange() {
        BmrFormula fixed = new BmrFormula() {                     // e.g. a value measured in a lab
            @Override
            public BmrFormulaType type() {
                return BmrFormulaType.MIFFLIN_ST_JEOR;
            }

            @Override
            public Result<BigDecimal> bmr(BodyStats body) {
                return Result.success(new BigDecimal("1500"));
            }
        };

        assertThat(EnergyExpenditure.of(fixed, ANA, ActivityLevel.LIGHT).orElseThrow().tdeeKcal())
                .isEqualTo(2063);                                    // 1500 × 1.375 = 2062.5 → 2063
    }

    // --- the formula names and the inputs

    @Test
    void eachNameGivesItsFormulaAndTheDefaultIsMifflinStJeor() {
        assertThat(BmrFormulaType.values()).allSatisfy(type -> assertThat(type.formula().type()).isEqualTo(type));
        assertThat(BmrFormulaType.DEFAULT).isEqualTo(BmrFormulaType.MIFFLIN_ST_JEOR);
        assertThat(BmrFormulaType.parse(" katch_mcardle ")).isEqualTo(Result.success(BmrFormulaType.KATCH_MCARDLE));
        assertThat(BmrFormulaType.parse("keto")).isEqualTo(Result.failure(NutritionErrors.FORMULA_UNKNOWN));
        assertThat(BmrFormulaType.parse(null)).isEqualTo(Result.failure(NutritionErrors.FORMULA_UNKNOWN));
    }

    @Test
    void theActivityMultipliersAreTheStandardOnes() {
        assertThat(Arrays.stream(ActivityLevel.values()).map(ActivityLevel::multiplier).map(BigDecimal::toPlainString))
                .containsExactly("1.2", "1.375", "1.55", "1.725", "1.9");
    }

    @Test
    void bodyStatsUseTheProfilesAndTheWeighInsRanges() {
        assertThat(BodyStats.of(Sex.MALE, 13, 100, "20").withBodyFat("3").bodyFatPercent()).isPresent();
        assertThat(BodyStats.of(Sex.MALE, 100, 250, "400").withBodyFat("70").ageYears()).isEqualTo(100);
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 12, 180, "80"));
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 101, 180, "80"));
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 25, 99, "80"));
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 25, 251, "80"));
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 25, 180, "19.9"));
        assertThatIllegalArgumentException().isThrownBy(() -> BodyStats.of(Sex.MALE, 25, 180, "400.1"));
        assertThatIllegalArgumentException().isThrownBy(() -> ION.withBodyFat("2.9"));
        assertThatIllegalArgumentException().isThrownBy(() -> ION.withBodyFat("70.1"));
    }

    @Test
    void anEnergyExpenditureIsPositiveAndNeverBelowTheBmr() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 0, 0));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1500, 1400));
    }

    private static void assertBmr(BmrFormula formula, BodyStats body, String expected) {
        assertThat(formula.bmr(body).orElseThrow()).isEqualByComparingTo(expected);
    }

    private static int tdee(BmrFormula formula, BodyStats body, ActivityLevel activity) {
        return EnergyExpenditure.of(formula, body, activity).orElseThrow().tdeeKcal();
    }
}
