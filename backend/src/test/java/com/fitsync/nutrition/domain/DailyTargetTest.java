package com.fitsync.nutrition.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-12, FR-13: the daily target, the water target, and the inputs a client types. */
class DailyTargetTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final Instant NOW = Instant.parse("2026-12-03T08:00:00Z");

    @Test
    void theWaterTargetIs35MlPerKgRoundedToTheNearest100Ml() {
        assertThat(WaterTarget.forWeight(new BigDecimal("60"))).isEqualTo(2100);       // 60 × 35 = 2100
        assertThat(WaterTarget.forWeight(new BigDecimal("75.4"))).isEqualTo(2600);     // 2639 → 2600
        assertThat(WaterTarget.forWeight(new BigDecimal("80"))).isEqualTo(2800);
        assertThat(WaterTarget.forWeight(new BigDecimal("30"))).isEqualTo(1500);       // 1050: at least 1.5 L
        assertThat(WaterTarget.forWeight(new BigDecimal("150"))).isEqualTo(4000);      // 5250: at most 4 L
    }

    @Test
    void theAgeIsTheAgeNotTheAgeWhenTheProfileWasFilledIn() {
        var profile = new BodyProfile(LocalDate.of(1996, 6, 15), Sex.FEMALE, 165, ActivityLevel.MODERATE, Goal.CUT);

        assertThat(profile.ageOn(LocalDate.of(2026, 6, 14))).isEqualTo(29);
        assertThat(profile.ageOn(LocalDate.of(2026, 6, 15))).isEqualTo(30);             // the birthday
    }

    @Test
    void bodyFatIsOptionalButSensibleWhenGiven() {
        assertThat(BodyStats.parseBodyFat(null)).isEqualTo(Result.success(Optional.empty()));
        assertThat(BodyStats.parseBodyFat(new BigDecimal("25.5")))
                .isEqualTo(Result.success(Optional.of(new BigDecimal("25.5"))));
        assertThat(BodyStats.parseBodyFat(new BigDecimal("2.9"))).isEqualTo(Result.failure(NutritionErrors.BODY_FAT_INVALID));
        assertThat(BodyStats.parseBodyFat(new BigDecimal("70.1"))).isEqualTo(Result.failure(NutritionErrors.BODY_FAT_INVALID));
        assertThat(BodyStats.parseBodyFat(new BigDecimal("25.55"))).isEqualTo(Result.failure(NutritionErrors.BODY_FAT_INVALID));
    }

    @Test
    void aTargetKeepsWhatItWasWorkedOutFrom() {
        var body = BodyStats.of(Sex.FEMALE, 30, 165, "60").withBodyFat("25");
        var energy = EnergyExpenditure.of(new KatchMcArdle(), body, ActivityLevel.MODERATE).orElseThrow();
        var target = NutritionTarget.calculate(energy, body.weightKg(), Goal.CUT.factory());

        var daily = DailyTarget.calculated(ANA, body, energy, target, NOW);

        assertThat(daily.ownerId()).isEqualTo(ANA);
        assertThat(daily.formula()).isEqualTo(BmrFormulaType.KATCH_MCARDLE);
        assertThat(daily.bodyFatPercent()).hasValue(new BigDecimal("25"));
        assertThat(daily.goal()).isEqualTo(Goal.CUT);
        assertThat(daily.weightKg()).isEqualByComparingTo("60");
        assertThat(daily.target().kcal()).isEqualTo(1664);                           // 2080 × 0.8
        assertThat(daily.waterMl()).isEqualTo(2100);
        assertThat(daily.calculatedAt()).isEqualTo(NOW);
    }

    @Test
    void theNumbersMustComeFromTheFormulaItNames() {
        var energy = new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 2046);
        var target = new NutritionTarget(Goal.MAINTAIN, BmrFormulaType.MIFFLIN_ST_JEOR, 2046, 108, 251, 68);

        assertThatIllegalArgumentException().isThrownBy(() -> DailyTarget.reconstitute(ANA,
                BmrFormulaType.HARRIS_BENEDICT, null, new BigDecimal("60"), energy, target, 2100, NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> DailyTarget.reconstitute(ANA,
                BmrFormulaType.MIFFLIN_ST_JEOR, null, new BigDecimal("60"), energy, target, 900, NOW));
    }

    @Test
    void onlyTheMealThatCrossesTheTargetReachesIt() {
        var daily = DailyTarget.reconstitute(ANA, BmrFormulaType.MIFFLIN_ST_JEOR, null, new BigDecimal("60"),
                new EnergyExpenditure(BmrFormulaType.MIFFLIN_ST_JEOR, 1320, 2046),
                new NutritionTarget(Goal.MAINTAIN, BmrFormulaType.MIFFLIN_ST_JEOR, 2046, 108, 251, 68), 2100, NOW);
        var today = new LogDate(LocalDate.of(2026, 12, 3));

        assertThat(daily.reachedBy(today, kcal("1500"), kcal("2100"), NOW))
                .hasValue(new DailyTargetReached(ANA, today, 2046, 2100, NOW));
        assertThat(daily.reachedBy(today, kcal("1500"), kcal("2000"), NOW)).isEmpty();        // still below
        assertThat(daily.reachedBy(today, kcal("2050"), kcal("2300"), NOW)).isEmpty();        // was already above
        // whole kcal, as the day shows them: 2045.50 is shown as 2046, "0 kcal left", so the target is reached
        assertThat(daily.reachedBy(today, kcal("1900"), kcal("2045.50"), NOW)).isPresent();
        assertThat(daily.reachedBy(today, kcal("1900"), kcal("2045.49"), NOW)).isEmpty();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new DailyTargetReached(ANA, today, 2046, 2000, NOW));             // not reached
    }

    private static BigDecimal kcal(String value) {
        return new BigDecimal(value);
    }
}
