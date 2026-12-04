package com.fitsync.reporting.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The three concrete reports (FR-27) over the same data: same skeleton and sums, different period, rows, title,
 * access and notes.
 */
class ReportsTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId MARIA = new UserId(UUID.randomUUID());
    private static final LocalDate WEDNESDAY = LocalDate.parse("2026-12-23");

    private final ReportingFakes modules = new ReportingFakes();

    @BeforeEach
    void anasWeek() {
        modules.targetKcal = 2000;
        modules.workout("2026-12-21", 10, "2000");
        modules.workout("2026-12-23", 12, "3000");
        modules.workout("2026-12-23", 3, "500");
        modules.weighIn("2026-12-21", "80.0", "80.4");
        modules.weighIn("2026-12-26", "79.6", "79.9");
        modules.food("2026-12-21", 3, "2100", 2000);                               // on target
        modules.food("2026-12-22", 2, "2500", 0);                                  // over by 25%
        modules.coachedBy.add(MARIA);
    }

    @Test
    void theWeeklyReportHasOneRowPerDay() {
        var report = new WeeklyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog)
                .generate(new ReportRequest(ANA, ANA, WEDNESDAY)).orElseThrow();

        assertThat(report.kind()).isEqualTo("WEEKLY");
        assertThat(report.title()).isEqualTo("Weekly report: 21 Dec 2026 – 27 Dec 2026");
        assertThat(report.rows()).hasSize(7).extracting(ReportRow::label)
                .startsWith("Mon 21 Dec", "Tue 22 Dec", "Wed 23 Dec");
        var wednesday = report.rows().get(2);
        assertThat(wednesday.workouts()).isEqualTo(2);
        assertThat(wednesday.volumeKg()).isEqualByComparingTo("3500");
        assertThat(report.rows().get(5).weightKg()).isEqualByComparingTo("79.9");

        var summary = report.summary();
        assertThat(summary.workouts()).isEqualTo(3);
        assertThat(summary.trainingDays()).isEqualTo(2);
        assertThat(summary.workingSets()).isEqualTo(25);
        assertThat(summary.volumeKg()).isEqualByComparingTo("5500");
        assertThat(summary.daysWithFood()).isEqualTo(2);
        assertThat(summary.daysOnCalorieTarget()).isEqualTo(1);
        assertThat(summary.averageKcal()).isEqualByComparingTo("2300");
        assertThat(summary.averageWaterMl()).isEqualTo(2000);
        assertThat(summary.weightChangeKg()).isEqualByComparingTo("-0.5");

        assertThat(report.notes()).containsExactly(
                "You trained on 2 of 7 days and logged food on 2 of 7 days.",
                "Your biggest day was Wed 23 Dec, with 3500 kg lifted.");
    }

    @Test
    void theMonthlyReportHasOneRowPerWeek() {
        var report = new MonthlyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog)
                .generate(new ReportRequest(ANA, ANA, WEDNESDAY)).orElseThrow();

        assertThat(report.kind()).isEqualTo("MONTHLY");
        assertThat(report.title()).isEqualTo("Monthly report: December 2026");
        assertThat(report.summary().days()).isEqualTo(31);
        assertThat(report.rows()).extracting(ReportRow::label).containsExactly(
                "1 Dec 2026 – 6 Dec 2026", "7 Dec 2026 – 13 Dec 2026", "14 Dec 2026 – 20 Dec 2026",
                "21 Dec 2026 – 27 Dec 2026", "28 Dec 2026 – 31 Dec 2026");
        assertThat(report.rows().get(3).workouts()).isEqualTo(3);
        assertThat(report.notes()).containsExactly(
                "You completed 3 workouts this month, 5500 kg lifted in all.",
                "Your weight trend changed by -0.5 kg (7-day average, 80.4 kg → 79.9 kg).",
                "Your strongest week was 21 Dec 2026 – 27 Dec 2026, with 5500 kg lifted.");
    }

    @Test
    void anEmptyMonthStillHasItsRowsAndOnlyTheNotesThatMakeSense() {
        var report = new MonthlyReport(modules.workoutLog, modules.weightLog, modules.nutritionLog)
                .generate(new ReportRequest(ANA, ANA, LocalDate.parse("2027-02-10"))).orElseThrow();

        assertThat(report.rows()).hasSize(4);
        assertThat(report.summary().averageKcal()).isNull();
        assertThat(report.notes()).containsExactly("You completed 0 workouts this month, 0 kg lifted in all.");
    }

    @Test
    void theCoachReportIsOnlyForTheClientsActiveCoachAndTalksAboutAdherence() {
        var weekly = new CoachClientReport(ReportPeriod.WEEK, modules.coachRelation, modules.workoutLog,
                modules.weightLog, modules.nutritionLog);

        assertThat(weekly.generate(new ReportRequest(ANA, ANA, WEDNESDAY)))       // not even the client
                .isEqualTo(Result.failure(ReportingErrors.CLIENT_NOT_FOUND));
        var report = weekly.generate(new ReportRequest(MARIA, ANA, WEDNESDAY)).orElseThrow();

        assertThat(report.kind()).isEqualTo("COACH_CLIENT");
        assertThat(report.title()).isEqualTo("Client report: 21 Dec 2026 – 27 Dec 2026");
        assertThat(report.rows()).hasSize(7).first().extracting(ReportRow::label).isEqualTo("Mon 21 Dec");
        assertThat(report.notes()).containsExactly(
                "Training: 3 workouts, 3 a week on average.",
                "Food logging: 2 of 7 days; on the calorie target (±10%) on 1 of them.",
                "Weight trend: -0.5 kg (7-day average).");
    }

    @Test
    void theCoachsMonthlyReportHasWeeklyRows() {
        var monthly = new CoachClientReport(ReportPeriod.MONTH, modules.coachRelation, modules.workoutLog,
                modules.weightLog, modules.nutritionLog);
        modules.weighIns.clear();

        var report = monthly.generate(new ReportRequest(MARIA, ANA, WEDNESDAY)).orElseThrow();

        assertThat(report.rows()).hasSize(5).first().extracting(ReportRow::label)
                .isEqualTo("1 Dec 2026 – 6 Dec 2026");
        assertThat(report.notes()).containsExactly(
                "Training: 3 workouts, 0.7 a week on average.",
                "Food logging: 2 of 31 days; on the calorie target (±10%) on 1 of them.",
                "Weight trend: not enough weigh-ins.");
    }
}
