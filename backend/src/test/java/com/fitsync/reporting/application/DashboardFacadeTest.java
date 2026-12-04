package com.fitsync.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.reporting.domain.ReportingFakes;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * <b>Facade</b> (FR-26): one call gathers the day from four modules (Nutrition, Training, Body Metrics, Identity)
 * and works out what the screen needs, so the caller knows none of them.
 */
class DashboardFacadeTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final LocalDate TODAY = LocalDate.parse("2026-12-23");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-23T18:00:00Z"), ZoneOffset.UTC);

    private final ReportingFakes modules = new ReportingFakes();
    private final DashboardFacade facade = new DashboardFacade(modules.nutritionLog, modules.workoutLog,
            modules.weightLog, modules.goalLookup, CLOCK);

    @Test
    void oneCallBringsTheDayFromFourModules() {
        modules.goal = "CUT";
        modules.targetKcal = 2000;
        modules.targetWaterMl = 2500;
        modules.food("2026-12-23", 3, "1650.4", 1200);
        modules.workout("2026-12-23", 12, "3500");
        modules.workout("2026-12-22", 10, "2000");                                // yesterday: not on today's card
        modules.weighIn("2026-12-01", "81.0", "81.2");
        modules.weighIn("2026-12-20", "80.0", "80.4");                            // the latest

        var dashboard = facade.dashboard(ANA, TODAY);

        assertThat(dashboard.date()).isEqualTo(TODAY);
        assertThat(dashboard.goal()).isEqualTo("CUT");
        assertThat(dashboard.nutrition().kcal()).isEqualByComparingTo("1650.4");
        assertThat(dashboard.nutrition().targetKcal()).isEqualTo(2000);
        assertThat(dashboard.nutrition().remainingKcal()).isEqualTo(350);         // 2000 - 1650
        assertThat(dashboard.nutrition().waterMl()).isEqualTo(1200);
        assertThat(dashboard.nutrition().targetWaterMl()).isEqualTo(2500);
        assertThat(dashboard.training().workouts()).isEqualTo(1);
        assertThat(dashboard.training().workingSets()).isEqualTo(12);
        assertThat(dashboard.training().volumeKg()).isEqualByComparingTo("3500");
        assertThat(dashboard.weight().date()).isEqualTo(LocalDate.parse("2026-12-20"));
        assertThat(dashboard.weight().average7dKg()).isEqualByComparingTo("80.4");
    }

    @Test
    void aNewClientGetsAnEmptyButCompleteDashboardForToday() {
        modules.weighIn("2026-11-01", "82.0", "82.0");                            // older than 30 days

        var dashboard = facade.dashboard(ANA, null);

        assertThat(dashboard.date()).isEqualTo(TODAY);                            // today, from the clock
        assertThat(dashboard.goal()).isNull();
        assertThat(dashboard.nutrition().kcal()).isZero();
        assertThat(dashboard.nutrition().targetKcal()).isNull();
        assertThat(dashboard.nutrition().remainingKcal()).isNull();
        assertThat(dashboard.training().workouts()).isZero();
        assertThat(dashboard.weight()).isNull();
    }
}
