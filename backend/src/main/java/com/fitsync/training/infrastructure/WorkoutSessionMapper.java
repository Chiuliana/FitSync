package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.AddSetLogCommand;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.EditSetLogCommand;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.LogCommand;
import com.fitsync.training.domain.RemoveSetLogCommand;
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
import com.fitsync.training.infrastructure.LogCommandRow.Kind;
import com.fitsync.training.infrastructure.LogCommandRow.SetColumns;
import com.fitsync.training.infrastructure.LogCommandRow.Stack;
import java.util.List;

/**
 * Converts a workout session between its domain shape and its database shape.
 * <p>
 * Loading uses the {@link WorkoutSessionBuilder} (pattern 1): the rows are a tree (session, exercises, sets), and
 * the builder rebuilds that tree step by step, keeping every id, and checks the session's rules once at the end.
 * The list order becomes the {@code position} column, and the {@code @OrderBy("position")} of the entities turns
 * it back into the same order when loading.
 * <p>
 * The undo/redo history (FR-07) is saved as one list of {@link LogCommandRow}s: the done commands first, then the
 * undone ones, each list latest first. The {@code switch} over the sealed {@link LogCommand} must cover every kind of
 * command, so adding a new kind without saving it does not compile.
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
        List<LogCommand> done = entity.getHistory().stream()
                .filter(row -> row.getStack() == Stack.DONE).map(WorkoutSessionMapper::toCommand).toList();
        List<LogCommand> undone = entity.getHistory().stream()
                .filter(row -> row.getStack() == Stack.UNDONE).map(WorkoutSessionMapper::toCommand).toList();
        return builder.history(done, undone).build();
    }

    private static LogCommand toCommand(LogCommandRow row) {
        var exercise = new SessionExerciseId(row.getSessionExerciseId());
        return switch (row.getKind()) {
            case ADD_SET -> new AddSetLogCommand(exercise, toSet(row.getSet()));
            case EDIT_SET -> new EditSetLogCommand(exercise, toSet(row.getBefore()), toSet(row.getSet()));
            case REMOVE_SET -> new RemoveSetLogCommand(exercise, toSet(row.getSet()), row.getSetPosition());
        };
    }

    private static SetEntry toSet(SetColumns set) {
        return SetEntry.reconstitute(new SetEntryId(set.id()), new Reps(set.reps()), new Weight(set.weightKg()),
                set.rpe() == null ? null : new Rpe(set.rpe()), set.warmup());
    }

    private static LogCommandRow toRow(Stack stack, LogCommand command) {
        return switch (command) {
            case AddSetLogCommand(var exercise, var set) ->
                    new LogCommandRow(stack, Kind.ADD_SET, exercise.value(), toColumns(set), null, null);
            case EditSetLogCommand(var exercise, var before, var after) ->
                    new LogCommandRow(stack, Kind.EDIT_SET, exercise.value(), toColumns(after), toColumns(before),
                            null);
            case RemoveSetLogCommand(var exercise, var set, var position) ->
                    new LogCommandRow(stack, Kind.REMOVE_SET, exercise.value(), toColumns(set), null,
                            (short) position);
        };
    }

    private static SetColumns toColumns(SetEntry set) {
        return new SetColumns(set.id().value(), (short) set.reps().value(), set.weight().kg(),
                set.rpe().map(Rpe::value).orElse(null), set.isWarmup());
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
        session.history().done().forEach(command -> entity.addToHistory(toRow(Stack.DONE, command)));
        session.history().undone().forEach(command -> entity.addToHistory(toRow(Stack.UNDONE, command)));
        return entity;
    }

    private WorkoutSessionMapper() {
    }
}
