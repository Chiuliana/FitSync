package com.fitsync.training.application;

import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SessionExercise;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.WorkoutSession;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A workout session in plain types for the web layer. Every change returns the whole session, so the logging screen
 * always shows exactly what was saved.
 *
 * @param completedAt {@code null} while the session is in progress
 * @param notes       {@code null} when there are none
 * @param canUndo     whether there is a set change to undo (FR-07); the screen shows the undo button only then
 * @param canRedo     whether there is an undone set change to redo
 */
public record WorkoutView(UUID id, Instant startedAt, Instant completedAt, String notes,
                          List<SessionExerciseView> exercises, boolean canUndo, boolean canRedo) {

    /** @param id the id of the exercise inside this session; {@code exerciseId} is the catalogue exercise */
    public record SessionExerciseView(UUID id, UUID exerciseId, List<SetView> sets) {
    }

    /** @param rpe {@code null} for a warm-up set */
    public record SetView(UUID id, int reps, BigDecimal weightKg, BigDecimal rpe, boolean warmup) {

        static SetView of(SetEntry set) {
            return new SetView(set.id().value(), set.reps().value(), set.weight().kg(),
                    set.rpe().map(Rpe::value).orElse(null), set.isWarmup());
        }
    }

    static WorkoutView of(WorkoutSession session) {
        return new WorkoutView(
                session.id().value(),
                session.startedAt(),
                session.completedAt().orElse(null),
                session.notes().orElse(null),
                session.exercises().stream().map(WorkoutView::exercise).toList(),
                session.canUndo(),
                session.canRedo());
    }

    private static SessionExerciseView exercise(SessionExercise exercise) {
        return new SessionExerciseView(exercise.id().value(), exercise.exerciseId().value(),
                exercise.sets().stream().map(SetView::of).toList());
    }
}
