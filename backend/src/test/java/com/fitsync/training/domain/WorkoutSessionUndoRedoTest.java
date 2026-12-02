package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** FR-07: the session writes every set change down as a command, so the latest changes can be undone and redone. */
class WorkoutSessionUndoRedoTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");

    private final SetEntry warmup = SetEntry.warmup(Reps.of(10), Weight.of("60"));
    private final SetEntry working = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));
    private final SetEntry lastSet = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("9"));

    private WorkoutSession session;
    private SessionExerciseId squat;

    @BeforeEach
    void setUp() {
        session = WorkoutSession.builder(CLIENT, STARTED).build();
        squat = session.addExercise(new ExerciseId(UUID.randomUUID())).orElseThrow();
    }

    @Test
    void aNewSessionHasNothingToUndoOrRedo() {
        assertThat(session.canUndo()).isFalse();
        assertThat(session.canRedo()).isFalse();
        assertThat(session.undo()).isEqualTo(Result.failure(TrainingErrors.NOTHING_TO_UNDO));
        assertThat(session.redo()).isEqualTo(Result.failure(TrainingErrors.NOTHING_TO_REDO));
    }

    @Test
    void addingAnExerciseIsNotUndoable() {
        assertThat(session.canUndo()).isFalse();
    }

    @Test
    void undoTakesAnAddedSetOutAndRedoPutsTheSameSetBack() {
        session.addSet(squat, working);

        assertThat(session.undo()).isEqualTo(Result.success(new AddSetLogCommand(squat, working)));
        assertThat(sets()).isEmpty();

        session.redo();
        assertThat(sets()).containsExactly(working);   // same id as before
    }

    @Test
    void editingASetKeepsItsIdAndUndoBringsBackTheOldValues() {
        session.addSet(squat, working);
        var typo = SetEntry.working(Reps.of(5), Weight.of("1000"), Rpe.of("8"));

        assertThat(session.editSet(working.id(), typo)).isEqualTo(Result.success(working.id()));
        assertThat(sets()).singleElement().satisfies(set -> {
            assertThat(set.id()).isEqualTo(working.id());
            assertThat(set.weight()).isEqualTo(Weight.of("1000"));
        });

        session.undo();
        assertThat(sets().getFirst().weight()).isEqualTo(Weight.of("100"));

        session.redo();
        assertThat(sets().getFirst().weight()).isEqualTo(Weight.of("1000"));
    }

    @Test
    void anEditCanTurnAWorkingSetIntoAWarmup() {
        session.addSet(squat, working);

        session.editSet(working.id(), SetEntry.warmup(Reps.of(5), Weight.of("100")));

        assertThat(sets().getFirst().isWarmup()).isTrue();
        assertThat(sets().getFirst().rpe()).isEmpty();
    }

    @Test
    void undoingARemovalPutsTheSetBackInTheSamePlace() {
        session.addSet(squat, warmup);
        session.addSet(squat, working);
        session.addSet(squat, lastSet);

        session.removeSet(working.id());
        assertThat(sets()).containsExactly(warmup, lastSet);

        session.undo();
        assertThat(sets()).containsExactly(warmup, working, lastSet);
    }

    @Test
    void severalUndosGoBackInTheReverseOrderOfTheChanges() {
        session.addSet(squat, warmup);
        session.addSet(squat, working);
        session.removeSet(warmup.id());

        session.undo();
        assertThat(sets()).containsExactly(warmup, working);
        session.undo();
        assertThat(sets()).containsExactly(warmup);
        session.undo();
        assertThat(sets()).isEmpty();
        assertThat(session.canUndo()).isFalse();
        assertThat(session.canRedo()).isTrue();
    }

    @Test
    void aNewChangeAfterUndoCannotBeFollowedByRedo() {
        session.addSet(squat, working);
        session.undo();

        session.addSet(squat, lastSet);

        assertThat(session.redo()).isEqualTo(Result.failure(TrainingErrors.NOTHING_TO_REDO));
        assertThat(sets()).containsExactly(lastSet);
    }

    @Test
    void undoWorksAcrossTheExercisesOfTheSession() {
        var bench = session.addExercise(new ExerciseId(UUID.randomUUID())).orElseThrow();
        session.addSet(squat, working);
        session.addSet(bench, lastSet);

        session.undo();

        assertThat(sets()).containsExactly(working);
        assertThat(session.findExercise(bench).orElseThrow().sets()).isEmpty();
    }

    @Test
    void aSetThatIsNotInTheSessionCannotBeEditedOrRemoved() {
        var unknown = SetEntryId.newId();

        assertThat(session.editSet(unknown, working)).isEqualTo(Result.failure(TrainingErrors.SET_NOT_FOUND));
        assertThat(session.removeSet(unknown)).isEqualTo(Result.failure(TrainingErrors.SET_NOT_FOUND));
        assertThat(session.canUndo()).isFalse();
    }

    @Test
    void aCompletedSessionCanNeitherChangeNorUndo() {
        var squatId = SessionExerciseId.newId();
        var completed = WorkoutSession.builder(CLIENT, STARTED)
                .completedAt(STARTED.plusSeconds(3600))
                .exercise(squatId, new ExerciseId(UUID.randomUUID())).set(working)
                .build();

        assertThat(completed.editSet(working.id(), lastSet)).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(completed.removeSet(working.id())).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(completed.undo()).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(completed.redo()).isEqualTo(Result.failure(TrainingErrors.WORKOUT_COMPLETED));
        assertThat(completed.canUndo()).isFalse();
        assertThat(completed.exercises().getFirst().sets()).containsExactly(working);
    }

    @Test
    void aSessionLoadedWithItsHistoryCanUndoChangesMadeBefore() {
        session.addSet(squat, working);
        session.addSet(squat, lastSet);
        session.undo();

        // What the database adapter does: rebuild the session from its parts, history included.
        var loaded = WorkoutSession.builder(CLIENT, STARTED)
                .id(session.id())
                .exercise(squat, session.findExercise(squat).orElseThrow().exerciseId()).set(working)
                .history(session.history().done(), session.history().undone())
                .build();

        assertThat(loaded.canUndo()).isTrue();
        assertThat(loaded.canRedo()).isTrue();
        loaded.redo();
        assertThat(loaded.findExercise(squat).orElseThrow().sets()).containsExactly(working, lastSet);
        loaded.undo();
        loaded.undo();
        assertThat(loaded.findExercise(squat).orElseThrow().sets()).isEmpty();
    }

    @Test
    void aSessionBuiltWithoutHistoryHasNothingToUndo() {
        var loaded = WorkoutSession.builder(CLIENT, STARTED).exercise(squat, new ExerciseId(UUID.randomUUID()))
                .set(working).build();

        assertThat(loaded.canUndo()).isFalse();
    }

    @Test
    void theSetOfAnIdIsFoundInWhicheverExerciseHoldsIt() {
        var bench = session.addExercise(new ExerciseId(UUID.randomUUID())).orElseThrow();
        session.addSet(bench, working);

        assertThat(session.findExerciseOfSet(working.id())).hasValueSatisfying(
                exercise -> assertThat(exercise.id()).isEqualTo(bench));
        assertThat(session.findExerciseOfSet(SetEntryId.newId())).isEmpty();
    }

    @Test
    void anEditedSetKeepsItsIdInTheCommandToo() {
        var other = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));

        assertThatThrownBy(() -> new EditSetLogCommand(squat, working, other))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RemoveSetLogCommand(squat, working, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private List<SetEntry> sets() {
        return session.findExercise(squat).orElseThrow().sets();
    }
}
