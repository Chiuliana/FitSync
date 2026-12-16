package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory stand-ins for the four modules Reporting reads, filled by a test. Each records how often it was asked, so
 * a test can show that a refused report reads nothing.
 */
public final class ReportingFakes {

    public final List<WorkoutDone> workouts = new ArrayList<>();
    public final List<WeighIn> weighIns = new ArrayList<>();
    public final Map<LocalDate, NutritionDay> days = new HashMap<>();
    public final Set<UserId> coachedBy = new HashSet<>();
    public String goal;
    public Integer targetKcal;
    public Integer targetWaterMl;
    public int reads;

    public final WorkoutLog workoutLog = (client, period) -> {
        reads++;
        return workouts.stream().filter(workout -> period.contains(workout.day())).toList();
    };

    public final WeightLog weightLog = (client, period) -> {
        reads++;
        return weighIns.stream().filter(weighIn -> period.contains(weighIn.date())).toList();
    };

    public final NutritionLog nutritionLog = new NutritionLog() {
        @Override
        public NutritionDay day(UserId client, LocalDate date) {
            reads++;
            return dayOrZeros(date);
        }

        @Override
        public List<NutritionDay> daysIn(UserId client, Period period) {
            reads++;
            return period.days().stream().map(ReportingFakes.this::dayOrZeros).toList();
        }
    };

    public final GoalLookup goalLookup = client -> Optional.ofNullable(goal);

    /** Coaches in {@code coachedBy} coach every client. */
    public final CoachRelation coachRelation = (coach, client) -> coachedBy.contains(coach);

    private NutritionDay dayOrZeros(LocalDate date) {
        return days.getOrDefault(date, new NutritionDay(date, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, 0, targetKcal, targetWaterMl));
    }

    public void workout(String day, int sets, String volumeKg) {
        workouts.add(new WorkoutDone(LocalDate.parse(day), sets, new BigDecimal(volumeKg)));
    }

    public void weighIn(String day, String kg, String average7dKg) {
        weighIns.add(new WeighIn(LocalDate.parse(day), new BigDecimal(kg), new BigDecimal(average7dKg)));
    }

    public void food(String day, int meals, String kcal, int waterMl) {
        var date = LocalDate.parse(day);
        days.put(date, new NutritionDay(date, meals, new BigDecimal(kcal), new BigDecimal("150"),
                new BigDecimal("200"), new BigDecimal("70"), waterMl, targetKcal, targetWaterMl));
    }
}
