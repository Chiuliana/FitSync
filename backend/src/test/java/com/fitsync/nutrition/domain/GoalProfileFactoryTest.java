package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Abstract Factory pattern (pattern 4), Nutrition's half, FR-12: each goal's factory creates a matching calorie
 * adjustment and macro split. Ana again (female, 30, 165 cm, 60 kg, moderately active): with Mifflin-St Jeor her BMR
 * is 1320 and her TDEE 2046 (see {@code BmrFormulaTest}). Every number is worked out by hand in the comments.
 */
class GoalProfileFactoryTest {

    private static final BigDecimal ANA_KG = new BigDecimal("60");
    private static final EnergyExpenditure ANA_MODERATE = new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 2046);

    @Test
    void maintain() {
        // kcal 2046 ± 0 = 2046
        // protein 1.8 × 60 = 108 g (432 kcal); fat 2046 × 0.30 / 9 = 68.2 → 68 g (612 kcal)
        // carbs (2046 − 432 − 612) / 4 = 1002 / 4 = 250.5 → 251 g
        assertThat(target(Goal.MAINTAIN)).isEqualTo(
                new NutritionTarget(Goal.MAINTAIN, BmrFormulaType.MIFFLIN_ST_JEOR, 2046, 108, 251, 68));
    }

    @Test
    void cut() {
        // kcal 2046 × 0.8 = 1636.8 → 1637 (above the BMR, 1320)
        // protein 2.2 × 60 = 132 g (528 kcal); fat 1637 × 0.25 / 9 = 45.47 → 45 g (405 kcal)
        // carbs (1637 − 528 − 405) / 4 = 704 / 4 = 176 g
        assertThat(target(Goal.CUT)).isEqualTo(
                new NutritionTarget(Goal.CUT, BmrFormulaType.MIFFLIN_ST_JEOR, 1637, 132, 176, 45));
    }

    @Test
    void bulk() {
        // kcal 2046 × 1.1 = 2250.6 → 2251
        // protein 1.8 × 60 = 108 g (432 kcal); fat 2251 × 0.25 / 9 = 62.53 → 63 g (567 kcal)
        // carbs (2251 − 432 − 567) / 4 = 1252 / 4 = 313 g
        assertThat(target(Goal.BULK)).isEqualTo(
                new NutritionTarget(Goal.BULK, BmrFormulaType.MIFFLIN_ST_JEOR, 2251, 108, 313, 63));
    }

    @Test
    void theClientUsesAnyFactoryWithoutKnowingWhichGoalItIs() {
        // The essence of Abstract Factory: one call, three families; the products always match their goal.
        var targets = Arrays.stream(Goal.values())
                .map(goal -> NutritionTarget.calculate(ANA_MODERATE, ANA_KG, goal.factory()))
                .toList();

        assertThat(targets).extracting(NutritionTarget::kcal).containsExactly(1637, 2251, 2046);   // CUT, BULK, MAINTAIN
        assertThat(targets).extracting(NutritionTarget::proteinG).containsExactly(132, 108, 108);
        // a cut has the fewest calories and the most protein: the family is consistent
    }

    @Test
    void aDeficitNeverGoesBelowTheBmr() {
        // Ana sitting all day: TDEE 1320.25 × 1.2 = 1584.3 → 1584; −20 % = 1267.2 → 1267, below her BMR of 1320.
        var sedentary = new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 1584);

        var cut = NutritionTarget.calculate(sedentary, ANA_KG, new CutProfileFactory());

        // kcal 1320; protein 132 g (528); fat 1320 × 0.25 / 9 = 36.67 → 37 g (333); carbs (1320 − 528 − 333) / 4 = 114.75 → 115
        assertThat(cut).isEqualTo(new NutritionTarget(Goal.CUT, BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 132, 115, 37));
    }

    @Test
    void theMacrosAddUpToTheCalories() {
        assertThat(Goal.values()).allSatisfy(goal -> {
            var target = target(goal);
            int kcalFromMacros = target.proteinG() * 4 + target.carbsG() * 4 + target.fatG() * 9;
            assertThat(kcalFromMacros).as(goal.name()).isBetween(target.kcal() - 6, target.kcal() + 6);
        });
    }

    @Test
    void theFormulasAndTheGoalsCombineFreely() {
        // Strategy (pattern 10) and Abstract Factory (pattern 4) meet in NutritionTarget without knowing each other.
        var body = BodyStats.of(Sex.FEMALE, 30, 165, "60").withBodyFat("25");
        var katch = EnergyExpenditure.of(new KatchMcArdle(), body, ActivityLevel.MODERATE).orElseThrow();   // TDEE 2080

        var target = NutritionTarget.calculate(katch, ANA_KG, Goal.CUT.factory());

        assertThat(target.formula()).isEqualTo(BmrFormulaType.KATCH_MCARDLE);
        assertThat(target.kcal()).isEqualTo(1664);                                    // 2080 × 0.8 = 1664
    }

    @Test
    void carbohydratesNeverGoBelowZero() {
        // 500 kcal for a 100 kg body: protein alone is 180 g = 720 kcal, more than the whole day.
        assertThat(MacroSplit.of("1.8", "0.25").split(500, new BigDecimal("100")).carbsG()).isZero();
    }

    @Test
    void everyGoalHasAFactoryThatBelongsToItAndTheNameIsRead() {
        assertThat(Goal.values()).allSatisfy(goal -> assertThat(goal.factory().goal()).isEqualTo(goal));
        assertThat(Goal.DEFAULT).isEqualTo(Goal.MAINTAIN);
        assertThat(Goal.parse(" cut ")).isEqualTo(Result.success(Goal.CUT));
        assertThat(Goal.parse("RECOMPOSITION")).isEqualTo(Result.failure(NutritionErrors.GOAL_UNKNOWN));
        assertThat(Goal.parse(null)).isEqualTo(Result.failure(NutritionErrors.GOAL_UNKNOWN));
    }

    @Test
    void theProductsRefuseImpossibleSettings() {
        assertThatIllegalArgumentException().isThrownBy(() -> CalorieAdjustment.of("-51"));
        assertThatIllegalArgumentException().isThrownBy(() -> CalorieAdjustment.of("51"));
        assertThatIllegalArgumentException().isThrownBy(() -> MacroSplit.of("0", "0.25"));
        assertThatIllegalArgumentException().isThrownBy(() -> MacroSplit.of("4.1", "0.25"));
        assertThatIllegalArgumentException().isThrownBy(() -> MacroSplit.of("2", "0"));
        assertThatIllegalArgumentException().isThrownBy(() -> MacroSplit.of("2", "0.51"));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new NutritionTarget(Goal.CUT, BmrFormulaType.MIFFLIN_ST_JEOR, 0, 1, 1, 1));
    }

    private static NutritionTarget target(Goal goal) {
        return NutritionTarget.calculate(ANA_MODERATE, ANA_KG, goal.factory());
    }
}
