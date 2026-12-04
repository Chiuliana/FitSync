package com.fitsync.reporting.application;

import com.fitsync.reporting.domain.ClientHistory;
import com.fitsync.reporting.domain.GoalLookup;
import com.fitsync.reporting.domain.NutritionLog;
import com.fitsync.reporting.domain.Period;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.reporting.domain.WeightLog;
import com.fitsync.reporting.domain.WorkoutLog;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * <b>Facade</b> (pattern 8, FR-26). The dashboard needs data from four modules: Nutrition (calories, macros, water),
 * Training (the day's workouts), Body Metrics (weight) and Identity (the goal). Without a facade, the screen would
 * make four calls and know four modules, their types and their rules ("remaining" calories, which weigh-in counts).
 * This class gives it <b>one simple call</b>, {@link #dashboard(UUID, LocalDate)}, and keeps the four subsystems
 * behind it: each is reached through a port of this module, so a change in one of them stays here.
 * <p>
 * How long a dashboard takes is logged, to check NFR-04 (under 500 ms).
 */
public final class DashboardFacade {

    /** How far back the dashboard looks for the latest weigh-in. */
    static final int WEIGHT_LOOKBACK_DAYS = 30;

    private static final Logger log = System.getLogger(DashboardFacade.class.getName());

    private final NutritionLog nutrition;
    private final WorkoutLog workouts;
    private final WeightLog weights;
    private final GoalLookup goals;
    private final Clock clock;

    public DashboardFacade(NutritionLog nutrition, WorkoutLog workouts, WeightLog weights, GoalLookup goals,
                           Clock clock) {
        this.nutrition = nutrition;
        this.workouts = workouts;
        this.weights = weights;
        this.goals = goals;
        this.clock = clock;
    }

    /** The client's dashboard for {@code date}, today when it is {@code null}. */
    public DashboardView dashboard(UUID clientId, LocalDate date) {
        long started = System.nanoTime();
        var client = new UserId(clientId);
        var day = date != null ? date : LocalDate.now(clock);

        var view = new DashboardView(day, goals.goalOf(client).orElse(null), nutritionOf(client, day),
                trainingOf(client, day), weightOf(client, day));

        log.log(Level.INFO, "Dashboard for {0} on {1} built in {2} ms (NFR-04: under 500 ms)", client, day,
                (System.nanoTime() - started) / 1_000_000);
        return view;
    }

    private DashboardView.Nutrition nutritionOf(UserId client, LocalDate day) {
        var eaten = nutrition.day(client, day);
        Integer remaining = eaten.targetKcal() == null ? null
                : eaten.targetKcal() - eaten.kcal().setScale(0, RoundingMode.HALF_UP).intValueExact();
        return new DashboardView.Nutrition(eaten.kcal(), eaten.proteinG(), eaten.carbsG(), eaten.fatG(),
                eaten.targetKcal(), remaining, eaten.waterMl(), eaten.targetWaterMl());
    }

    private DashboardView.Training trainingOf(UserId client, LocalDate day) {
        var today = new ClientHistory(Period.day(day), workouts.completedIn(client, Period.day(day)), List.of(),
                List.of());
        return new DashboardView.Training(today.workouts().size(), today.workingSets(), today.volumeKg());
    }

    private DashboardView.Weight weightOf(UserId client, LocalDate day) {
        var recent = weights.weighInsIn(client, new Period(day.minusDays(WEIGHT_LOOKBACK_DAYS - 1L), day));
        return recent.isEmpty() ? null : recent.stream()
                .reduce((first, second) -> second)                                   // the latest
                .map(latest -> new DashboardView.Weight(latest.date(), latest.kg(), latest.average7dKg()))
                .orElseThrow();
    }
}
