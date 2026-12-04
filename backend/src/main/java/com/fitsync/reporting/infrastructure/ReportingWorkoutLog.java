package com.fitsync.reporting.infrastructure;

import com.fitsync.reporting.domain.Period;
import com.fitsync.reporting.domain.UserId;
import com.fitsync.reporting.domain.WorkoutDone;
import com.fitsync.reporting.domain.WorkoutLog;
import com.fitsync.training.contracts.WorkoutSummary;
import com.fitsync.training.contracts.Workouts;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/** Implements {@link WorkoutLog} with Training's public {@code Workouts} contract; days in the clock's zone. */
@Component
class ReportingWorkoutLog implements WorkoutLog {

    private final Workouts workouts;
    private final Clock clock;

    ReportingWorkoutLog(Workouts workouts, Clock clock) {
        this.workouts = workouts;
        this.clock = clock;
    }

    @Override
    public List<WorkoutDone> completedIn(UserId client, Period period) {
        var zone = clock.getZone();
        return workouts.completedSince(client.value(), period.from().atStartOfDay(zone).toInstant()).stream()
                .sorted(Comparator.comparing(WorkoutSummary::completedAt))
                .map(workout -> new WorkoutDone(workout.completedAt().atZone(zone).toLocalDate(),
                        workout.workingSets(), workout.volumeKg()))
                .filter(workout -> period.contains(workout.day()))
                .toList();
    }
}
