package com.fitsync.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.metrics.contracts.BodyWeightPoint;
import com.fitsync.nutrition.contracts.NutritionDaySummary;
import com.fitsync.nutrition.contracts.NutritionDays;
import com.fitsync.reporting.domain.NutritionDay;
import com.fitsync.reporting.domain.Period;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.reporting.domain.WorkoutDone;
import com.fitsync.training.contracts.WorkoutSummary;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Each adapter turns one module's public contract into Reporting's own types, and keeps only what was asked for. */
class ReportingAdaptersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UserId CLIENT = new UserId(ANA);
    private static final Period DEC_21_TO_22 = new Period(LocalDate.parse("2026-12-21"), LocalDate.parse("2026-12-22"));

    @Test
    void workoutsAreKeptOnlyForTheDaysOfThePeriodTheOldestFirst() {
        List<Instant> asked = new java.util.ArrayList<>();
        var log = new ReportingWorkoutLog((client, since) -> {
            asked.add(since);
            return List.of(
                    workout("2026-12-23T08:00:00Z", 9, "900"),                     // after the period
                    workout("2026-12-22T23:59:00Z", 5, "500"),
                    workout("2026-12-21T07:00:00Z", 10, "1000"));
        }, Clock.systemUTC());

        assertThat(log.completedIn(CLIENT, DEC_21_TO_22)).containsExactly(
                new WorkoutDone(LocalDate.parse("2026-12-21"), 10, new BigDecimal("1000")),
                new WorkoutDone(LocalDate.parse("2026-12-22"), 5, new BigDecimal("500")));
        assertThat(asked).containsExactly(Instant.parse("2026-12-21T00:00:00Z"));
    }

    @Test
    void theOtherModulesAreTranslatedFieldByField() {
        var weights = new ReportingWeightLog((client, from, to) -> List.of(
                new BodyWeightPoint(from, new BigDecimal("80.0"), new BigDecimal("80.4"))));
        var nutrition = new ReportingNutritionLog(new NutritionDays() {
            @Override
            public NutritionDaySummary day(UUID client, LocalDate date) {
                return new NutritionDaySummary(date, 2, new BigDecimal("1500"), new BigDecimal("100"),
                        new BigDecimal("150"), new BigDecimal("50"), 1200, 2000, 2500);
            }

            @Override
            public List<NutritionDaySummary> days(UUID client, LocalDate from, LocalDate to) {
                return List.of(day(client, from), day(client, to));
            }
        });
        var goals = new ReportingGoalLookup(user -> user.equals(ANA) ? Optional.of(new ClientProfile(ANA,
                LocalDate.parse("1995-05-05"), "FEMALE", 168, "MODERATE", "CUT")) : Optional.empty());
        var coaching = new ReportingCoachRelation((coach, client) -> coach.equals(ANA));

        assertThat(weights.weighInsIn(CLIENT, DEC_21_TO_22)).singleElement()
                .satisfies(weighIn -> assertThat(weighIn.average7dKg()).isEqualByComparingTo("80.4"));
        var day = nutrition.day(CLIENT, LocalDate.parse("2026-12-21"));
        assertThat(day.meals()).isEqualTo(2);
        assertThat(day.targetKcal()).isEqualTo(2000);
        assertThat(day.targetWaterMl()).isEqualTo(2500);
        assertThat(nutrition.daysIn(CLIENT, DEC_21_TO_22)).extracting(NutritionDay::date)
                .containsExactly(DEC_21_TO_22.from(), DEC_21_TO_22.to());
        assertThat(goals.goalOf(CLIENT)).hasValue("CUT");
        assertThat(goals.goalOf(new UserId(UUID.randomUUID()))).isEmpty();
        assertThat(coaching.isActiveCoachOf(CLIENT, new UserId(UUID.randomUUID()))).isTrue();
        assertThat(coaching.isActiveCoachOf(new UserId(UUID.randomUUID()), CLIENT)).isFalse();
    }

    private static WorkoutSummary workout(String completedAt, int sets, String volumeKg) {
        var at = Instant.parse(completedAt);
        return new WorkoutSummary(UUID.randomUUID(), at.minusSeconds(3600), at, 2, sets, new BigDecimal(volumeKg));
    }

}
