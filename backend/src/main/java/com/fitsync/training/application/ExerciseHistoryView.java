package com.fitsync.training.application;

import com.fitsync.training.application.WorkoutView.SetView;
import com.fitsync.training.domain.ExerciseHistory;
import com.fitsync.training.domain.ExercisePerformance;
import com.fitsync.training.domain.PersonalRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A client's history on one exercise, in plain types for the web layer (FR-08).
 *
 * @param maxWeight the maximum-weight record; {@code null} before the first completed workout with the exercise
 * @param workouts  the completed workouts with the exercise, the newest first
 */
public record ExerciseHistoryView(UUID exerciseId, RecordView maxWeight, List<PerformanceView> workouts) {

    /** @param workoutId the workout in which the record was set */
    public record RecordView(BigDecimal weightKg, UUID workoutId, Instant achievedAt) {
    }

    /** The sets of the exercise in one completed workout, warm-ups included, in the order they were done. */
    public record PerformanceView(UUID workoutId, Instant completedAt, List<SetView> sets) {
    }

    static ExerciseHistoryView of(ExerciseHistory history, Optional<PersonalRecord> maxWeight) {
        return new ExerciseHistoryView(
                history.exerciseId().value(),
                maxWeight.map(record -> new RecordView(record.value().kg(), record.sessionId().value(),
                        record.achievedAt())).orElse(null),
                history.performances().stream().map(ExerciseHistoryView::performance).toList());
    }

    private static PerformanceView performance(ExercisePerformance performance) {
        return new PerformanceView(performance.sessionId().value(), performance.completedAt(),
                performance.sets().stream().map(SetView::of).toList());
    }
}
