package com.fitsync.reporting.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A client's workouts, weigh-ins and nutrition days over a period, with the sums every report needs. Read once per
 * report; each row and the summary are worked out from it.
 */
public record ClientHistory(Period period, List<WorkoutDone> workouts, List<WeighIn> weighIns,
                            List<NutritionDay> nutrition) {

    public ClientHistory {
        Objects.requireNonNull(period, "period must not be null");
        workouts = List.copyOf(workouts);
        weighIns = weighIns.stream().sorted(Comparator.comparing(WeighIn::date)).toList();
        nutrition = List.copyOf(nutrition);
    }

    /** Only what falls inside {@code part}. */
    public ClientHistory within(Period part) {
        return new ClientHistory(part,
                workouts.stream().filter(workout -> part.contains(workout.day())).toList(),
                weighIns.stream().filter(weighIn -> part.contains(weighIn.date())).toList(),
                nutrition.stream().filter(day -> part.contains(day.date())).toList());
    }

    public int workingSets() {
        return workouts.stream().mapToInt(WorkoutDone::workingSets).sum();
    }

    public BigDecimal volumeKg() {
        return workouts.stream().map(WorkoutDone::volumeKg).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Days with at least one workout. */
    public int trainingDays() {
        return (int) workouts.stream().map(WorkoutDone::day).distinct().count();
    }

    public int daysWithFood() {
        return (int) nutrition.stream().filter(NutritionDay::logged).count();
    }

    public int daysOnCalorieTarget() {
        return (int) nutrition.stream().filter(NutritionDay::onCalorieTarget).count();
    }

    /** Over the days with food logged; {@code null} when there were none. */
    public BigDecimal averageKcal() {
        var logged = nutrition.stream().filter(NutritionDay::logged).toList();
        if (logged.isEmpty()) {
            return null;
        }
        return logged.stream().map(NutritionDay::kcal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(logged.size()), 0, RoundingMode.HALF_UP);
    }

    /** Over the days with water logged; {@code null} when there were none. */
    public Integer averageWaterMl() {
        var days = nutrition.stream().filter(day -> day.waterMl() > 0).toList();
        if (days.isEmpty()) {
            return null;
        }
        return (int) Math.round(days.stream().mapToInt(NutritionDay::waterMl).average().orElseThrow());
    }

    /** The 7-day average at the first weigh-in; {@code null} without one. */
    public BigDecimal weightStartKg() {
        return weighIns.isEmpty() ? null : weighIns.getFirst().average7dKg();
    }

    /** The 7-day average at the last weigh-in; {@code null} without one. */
    public BigDecimal weightEndKg() {
        return weighIns.isEmpty() ? null : weighIns.getLast().average7dKg();
    }

    /** Last minus first; {@code null} with fewer than two weigh-ins. */
    public BigDecimal weightChangeKg() {
        return weighIns.size() < 2 ? null : weightEndKg().subtract(weightStartKg());
    }

    public ReportRow row(String label) {
        return new ReportRow(label, period, workouts.size(), workingSets(), volumeKg(), averageKcal(),
                averageWaterMl(), weightEndKg());
    }

    public ReportSummary summary() {
        return new ReportSummary(period.days().size(), workouts.size(), trainingDays(), workingSets(), volumeKg(),
                daysWithFood(), daysOnCalorieTarget(), averageKcal(), averageWaterMl(), weightStartKg(),
                weightEndKg(), weightChangeKg());
    }
}
