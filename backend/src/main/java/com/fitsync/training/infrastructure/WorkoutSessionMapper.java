package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SessionExercise;
import com.fitsync.training.domain.SessionExerciseId;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.SetEntryId;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionBuilder;
import com.fitsync.training.domain.WorkoutSessionId;
import java.util.List;

/**
 * Converts a workout session between its domain shape and its database shape.
 * <p>
 * Loading uses the {@link WorkoutSessionBuilder} (pattern 1): the rows are a tree (session, exercises, sets), and
 * the builder rebuilds that tree step by step, keeping every id, and checks the session's rules once at the end.
 * The list order becomes the {@code position} column, and the {@code @OrderBy("position")} of the entities turns
 * it back into the same order when loading.
 */
final class WorkoutSessionMapper {

    static WorkoutSession toDomain(WorkoutSessionJpaEntity entity) {
        WorkoutSessionBuilder builder = WorkoutSession.builder(new ClientId(entity.getClientId()), entity.getStartedAt())
                .id(new WorkoutSessionId(entity.getId()))
                .notes(entity.getNotes());
        if (entity.getCompletedAt() != null) {
            builder.completedAt(entity.getCompletedAt());
        }
        for (SessionExerciseJpaEntity exercise : entity.getExercises()) {
            builder.exercise(new SessionExerciseId(exercise.getId()), new ExerciseId(exercise.getExerciseId()));
            for (SetEntryJpaEntity set : exercise.getSets()) {
                builder.set(SetEntry.reconstitute(new SetEntryId(set.getId()), new Reps(set.getReps()),
                        new Weight(set.getWeightKg()), set.getRpe() == null ? null : new Rpe(set.getRpe()),
                        set.isWarmup()));
            }
        }
        return builder.build();
    }

    static WorkoutSessionJpaEntity toEntity(WorkoutSession session) {
        var entity = new WorkoutSessionJpaEntity(session.id().value(), session.clientId().value(),
                session.startedAt(), session.completedAt().orElse(null), session.notes().orElse(null));
        List<SessionExercise> exercises = session.exercises();
        for (int position = 0; position < exercises.size(); position++) {
            SessionExercise exercise = exercises.get(position);
            var exerciseEntity = new SessionExerciseJpaEntity(exercise.id().value(), entity,
                    exercise.exerciseId().value(), (short) position);
            List<SetEntry> sets = exercise.sets();
            for (int setPosition = 0; setPosition < sets.size(); setPosition++) {
                SetEntry set = sets.get(setPosition);
                exerciseEntity.addSet(new SetEntryJpaEntity(set.id().value(), exerciseEntity, (short) setPosition,
                        (short) set.reps().value(), set.weight().kg(), set.rpe().map(Rpe::value).orElse(null),
                        set.isWarmup()));
            }
            entity.addExercise(exerciseEntity);
        }
        return entity;
    }

    private WorkoutSessionMapper() {
    }
}
