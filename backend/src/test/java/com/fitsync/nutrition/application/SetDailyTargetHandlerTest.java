package com.fitsync.nutrition.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.nutrition.domain.ActivityLevel;
import com.fitsync.nutrition.domain.BodyProfile;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.DailyTarget;
import com.fitsync.nutrition.domain.DailyTargetRepository;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.NutritionErrors;
import com.fitsync.nutrition.domain.Sex;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * FR-12, FR-13: the daily target, worked out from the profile and the weight of the other modules (through
 * Nutrition's ports), the chosen formula (Strategy) and the goal's family (Abstract Factory). Ana again: female,
 * born 15 June 1996 (30 on 3 December 2026), 165 cm, moderately active, 60 kg; numbers as in the domain tests.
 */
class SetDailyTargetHandlerTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T08:00:00Z"), ZoneOffset.UTC);

    private final Map<ClientId, BodyProfile> profiles = new HashMap<>();
    private final Map<ClientId, BigDecimal> weights = new HashMap<>();
    private final InMemoryTargets targets = new InMemoryTargets();
    private final SetDailyTargetHandler set = new SetDailyTargetHandler(targets,
            client -> Optional.ofNullable(profiles.get(client)), client -> Optional.ofNullable(weights.get(client)),
            CLOCK);
    private final RecalculateDailyTargetHandler recalculate = new RecalculateDailyTargetHandler(targets, set);
    private final GetDailyTargetHandler get = new GetDailyTargetHandler(targets);

    @Test
    void worksOutTheTargetsFromTheProfileTheWeightAndTheDefaultFormula() {
        anaWants(Goal.MAINTAIN);

        var target = set.handle(new SetDailyTargetCommand(ANA, null, null)).orElseThrow();

        assertThat(target.formula()).isEqualTo("MIFFLIN_ST_JEOR");
        assertThat(target.goal()).isEqualTo("MAINTAIN");
        assertThat(target.weightKg()).isEqualByComparingTo("60");
        assertThat(target.bmrKcal()).isEqualTo(1320);
        assertThat(target.tdeeKcal()).isEqualTo(2046);
        assertThat(target.kcal()).isEqualTo(2046);
        assertThat(target.proteinG()).isEqualTo(108);
        assertThat(target.carbsG()).isEqualTo(251);
        assertThat(target.fatG()).isEqualTo(68);
        assertThat(target.waterMl()).isEqualTo(2100);
        assertThat(target.calculatedAt()).isEqualTo(CLOCK.instant());
        assertThat(get.handle(ANA).orElseThrow()).isEqualTo(target);
    }

    @Test
    void theGoalAndTheFormulaChangeTheNumbers() {
        anaWants(Goal.CUT);

        // Harris-Benedict: TDEE 2145 (BmrFormulaTest); cut: 2145 × 0.8 = 1716
        assertThat(set.handle(new SetDailyTargetCommand(ANA, "HARRIS_BENEDICT", null)).orElseThrow().kcal())
                .isEqualTo(1716);
        // Katch-McArdle with 25 % body fat: TDEE 2080; cut: 1664. Setting it again replaces the target.
        var katch = set.handle(new SetDailyTargetCommand(ANA, "katch_mcardle", new BigDecimal("25"))).orElseThrow();
        assertThat(katch.kcal()).isEqualTo(1664);
        assertThat(katch.bodyFatPercent()).isEqualByComparingTo("25");
        assertThat(get.handle(ANA).orElseThrow().formula()).isEqualTo("KATCH_MCARDLE");
    }

    @Test
    void katchMcArdleNeedsTheBodyFatTheClientGives() {
        anaWants(Goal.CUT);

        assertRefused(new SetDailyTargetCommand(ANA, "KATCH_MCARDLE", null), NutritionErrors.BODY_FAT_REQUIRED);
    }

    @Test
    void refusesUnknownChoicesAndMissingData() {
        assertRefused(new SetDailyTargetCommand(ANA, "KETO", null), NutritionErrors.FORMULA_UNKNOWN);
        assertRefused(new SetDailyTargetCommand(ANA, null, new BigDecimal("90")), NutritionErrors.BODY_FAT_INVALID);
        assertRefused(new SetDailyTargetCommand(ANA, null, null), NutritionErrors.PROFILE_MISSING);
        profiles.put(new ClientId(ANA), anaProfile(Goal.CUT));
        assertRefused(new SetDailyTargetCommand(ANA, null, null), NutritionErrors.WEIGHT_MISSING);

        assertThat(targets.saved).isEmpty();
        assertThat(get.handle(ANA)).isEqualTo(Result.failure(NutritionErrors.TARGET_NOT_SET));
    }

    @Test
    void recalculatingKeepsTheFormulaAndTheBodyFatAndFollowsTheNewGoal() {
        anaWants(Goal.CUT);
        set.handle(new SetDailyTargetCommand(ANA, "KATCH_MCARDLE", new BigDecimal("25")));
        anaWants(Goal.BULK);

        assertThat(recalculate.handle(new RecalculateDailyTargetCommand(ANA))).isTrue();

        var target = get.handle(ANA).orElseThrow();
        assertThat(target.formula()).isEqualTo("KATCH_MCARDLE");
        assertThat(target.goal()).isEqualTo("BULK");
        assertThat(target.kcal()).isEqualTo(2288);                   // 2080 × 1.1
    }

    @Test
    void recalculatingNeverSetsAFirstTargetAndKeepsTheOldOneWhenItCannot() {
        anaWants(Goal.CUT);
        assertThat(recalculate.handle(new RecalculateDailyTargetCommand(ANA))).isFalse();
        assertThat(targets.saved).isEmpty();

        var before = set.handle(new SetDailyTargetCommand(ANA, null, null)).orElseThrow();
        weights.clear();
        assertThat(recalculate.handle(new RecalculateDailyTargetCommand(ANA))).isFalse();
        assertThat(get.handle(ANA).orElseThrow()).isEqualTo(before);
    }

    private void anaWants(Goal goal) {
        profiles.put(new ClientId(ANA), anaProfile(goal));
        weights.put(new ClientId(ANA), new BigDecimal("60"));
    }

    private static BodyProfile anaProfile(Goal goal) {
        return new BodyProfile(LocalDate.of(1996, 6, 15), Sex.FEMALE, 165, ActivityLevel.MODERATE, goal);
    }

    private void assertRefused(SetDailyTargetCommand command, DomainError error) {
        assertThat(set.handle(command)).isEqualTo(Result.failure(error));
    }

    private static final class InMemoryTargets implements DailyTargetRepository {
        final Map<ClientId, DailyTarget> saved = new HashMap<>();

        @Override
        public Optional<DailyTarget> findByOwner(ClientId owner) {
            return Optional.ofNullable(saved.get(owner));
        }

        @Override
        public void save(DailyTarget target) {
            saved.put(target.ownerId(), target);
        }
    }
}
