package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryWorkoutSessionRepository;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SetValidationChain;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * FR-07 use cases in plain Java. The fake repository hands out a fresh copy on every load, like a database, so each
 * call below behaves like a separate HTTP request: undo works only because the history is saved with the session.
 */
class UndoRedoHandlersTest {

    private static final Instant NOW = Instant.parse("2026-12-02T17:00:00Z");
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));

    private final InMemoryWorkoutSessionRepository sessions = new InMemoryWorkoutSessionRepository();
    private final InMemoryExerciseRepository exercises = new InMemoryExerciseRepository(BENCH);
    private final StartWorkoutHandler start = new StartWorkoutHandler(sessions, Clock.fixed(NOW, ZoneOffset.UTC));
    private final AddExerciseHandler addExercise = new AddExerciseHandler(sessions, exercises);
    private final AddSetHandler addSet = new AddSetHandler(sessions, exercises, SetValidationChain.standard());
    private final EditSetHandler editSet = new EditSetHandler(sessions, exercises, SetValidationChain.standard());
    private final RemoveSetHandler removeSet = new RemoveSetHandler(sessions);
    private final UndoHandler undo = new UndoHandler(sessions);
    private final RedoHandler redo = new RedoHandler(sessions);
    private final UUID ana = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    private UUID workoutId;
    private UUID bench;

    @BeforeEach
    void setUp() {
        workoutId = start.handle(new StartWorkoutCommand(ana, null)).orElseThrow().id();
        bench = addExercise.handle(new AddExerciseCommand(ana, workoutId, BENCH.id().value()))
                .orElseThrow().exercises().getFirst().id();
    }

    @Test
    void undoAndRedoWorkAcrossRequests() {
        var logged = addSet(5, "100", "8", false);
        assertThat(logged.canUndo()).isTrue();
        assertThat(logged.canRedo()).isFalse();

        var undone = undo.handle(new UndoCommand(ana, workoutId)).orElseThrow();
        assertThat(undone.exercises().getFirst().sets()).isEmpty();
        assertThat(undone.canUndo()).isFalse();
        assertThat(undone.canRedo()).isTrue();

        var redone = redo.handle(new RedoCommand(ana, workoutId)).orElseThrow();
        assertThat(redone.exercises().getFirst().sets()).singleElement()
                .satisfies(set -> assertThat(set.id()).isEqualTo(logged.exercises().getFirst().sets().getFirst().id()));
    }

    @Test
    void editsASetKeepingItsIdAndUndoBringsBackTheOldValues() {
        var setId = addSet(5, "100", "8", false).exercises().getFirst().sets().getFirst().id();

        var edited = editSet.handle(edit(ana, setId, 5, "102.5", "9", false)).orElseThrow();
        assertThat(edited.exercises().getFirst().sets()).singleElement().satisfies(set -> {
            assertThat(set.id()).isEqualTo(setId);
            assertThat(set.weightKg()).isEqualByComparingTo("102.5");
        });

        var undone = undo.handle(new UndoCommand(ana, workoutId)).orElseThrow();
        assertThat(undone.exercises().getFirst().sets().getFirst().weightKg()).isEqualByComparingTo("100");
    }

    @Test
    void anEditPassesTheSameValidationChainAsANewSetAndSavesNothingWhenRefused() {
        var setId = addSet(5, "100", "8", false).exercises().getFirst().sets().getFirst().id();
        int savesBefore = sessions.saves;

        assertThat(editSet.handle(edit(ana, setId, 5, "101", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.setWeightNotOnStep(BENCH.weightStep())));
        assertThat(editSet.handle(edit(ana, setId, 0, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.SET_REPS_INVALID));
        assertThat(sessions.saves).isEqualTo(savesBefore);
    }

    @Test
    void anEditedSetIsNotComparedWithItsOwnOldVersion() {
        // The only working set is 100 kg. Turning it into an 80 kg warm-up would break "a warm-up is lighter than
        // the heaviest working set" only if the set were compared with its own old version.
        var setId = addSet(5, "100", "8", false).exercises().getFirst().sets().getFirst().id();

        assertThat(editSet.handle(edit(ana, setId, 10, "80", null, true)).isSuccess()).isTrue();
    }

    @Test
    void removesASetAndUndoPutsItBack() {
        addSet(10, "60", null, true);
        var withTwo = addSet(5, "100", "8", false);
        var warmupId = withTwo.exercises().getFirst().sets().getFirst().id();

        var removed = removeSet.handle(new RemoveSetCommand(ana, workoutId, warmupId)).orElseThrow();
        assertThat(removed.exercises().getFirst().sets()).hasSize(1);

        var undone = undo.handle(new UndoCommand(ana, workoutId)).orElseThrow();
        assertThat(undone.exercises().getFirst().sets().getFirst().id()).isEqualTo(warmupId);
    }

    @Test
    void nothingToUndoOrRedoIsReportedAndNothingIsSaved() {
        int savesBefore = sessions.saves;

        assertThat(undo.handle(new UndoCommand(ana, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.NOTHING_TO_UNDO));
        assertThat(redo.handle(new RedoCommand(ana, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.NOTHING_TO_REDO));
        assertThat(sessions.saves).isEqualTo(savesBefore);
    }

    @Test
    void anUnknownSetIsNotFound() {
        assertThat(editSet.handle(edit(ana, UUID.randomUUID(), 5, "100", "8", false)))
                .isEqualTo(Result.failure(TrainingErrors.SET_NOT_FOUND));
        assertThat(removeSet.handle(new RemoveSetCommand(ana, workoutId, UUID.randomUUID())))
                .isEqualTo(Result.failure(TrainingErrors.SET_NOT_FOUND));
    }

    @Test
    void anotherClientCannotChangeOrUndoTheWorkout() {
        var setId = addSet(5, "100", "8", false).exercises().getFirst().sets().getFirst().id();

        assertThat(editSet.handle(edit(bob, setId, 5, "100", "9", false)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(removeSet.handle(new RemoveSetCommand(bob, workoutId, setId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(undo.handle(new UndoCommand(bob, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
        assertThat(redo.handle(new RedoCommand(bob, workoutId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_NOT_FOUND));
    }

    @Test
    void aCompletedWorkoutCannotBeUndone() {
        var completed = WorkoutSession.builder(new ClientId(ana), NOW)
                .completedAt(NOW.plusSeconds(3600))
                .exercise(BENCH.id()).workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
                .build();
        sessions.save(completed);
        var completedId = completed.id().value();
        var setId = completed.exercises().getFirst().sets().getFirst().id().value();

        assertThat(undo.handle(new UndoCommand(ana, completedId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(removeSet.handle(new RemoveSetCommand(ana, completedId, setId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(editSet.handle(edit(ana, setId, 5, "100", "9", false, completedId)))
                .isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(sessions.saved.get(new WorkoutSessionId(completedId)).exercises().getFirst().sets()).hasSize(1);
    }

    // --- helpers

    private WorkoutView addSet(int reps, String kg, String rpe, boolean warmup) {
        return addSet.handle(new AddSetCommand(ana, workoutId, bench, reps, new BigDecimal(kg),
                rpe == null ? null : new BigDecimal(rpe), warmup)).orElseThrow();
    }

    private EditSetCommand edit(UUID client, UUID setId, int reps, String kg, String rpe, boolean warmup) {
        return edit(client, setId, reps, kg, rpe, warmup, workoutId);
    }

    private static EditSetCommand edit(UUID client, UUID setId, int reps, String kg, String rpe, boolean warmup,
                                       UUID workout) {
        return new EditSetCommand(client, workout, setId, reps, new BigDecimal(kg),
                rpe == null ? null : new BigDecimal(rpe), warmup);
    }
}
