package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CompletedWorkout;
import com.fitsync.coaching.domain.TrainingLog;
import com.fitsync.training.contracts.Workouts;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/** Implements {@link TrainingLog} with Training's public {@code Workouts} contract. */
@Component
class TrainingWorkoutLog implements TrainingLog {

    private final Workouts workouts;

    TrainingWorkoutLog(Workouts workouts) {
        this.workouts = workouts;
    }

    @Override
    public List<CompletedWorkout> completedSince(ClientId client, Instant since) {
        return workouts.completedSince(client.value(), since).stream()
                .map(w -> new CompletedWorkout(w.id(), w.completedAt(), w.exercises(), w.workingSets(), w.volumeKg()))
                .toList();
    }
}
