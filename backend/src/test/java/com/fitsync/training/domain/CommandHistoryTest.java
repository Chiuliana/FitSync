package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Command pattern (pattern 13): the invoker keeps the actions in order and only calls execute and undo, whatever the
 * action is. The receiver here is a real session with one exercise.
 */
class CommandHistoryTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");

    private final SessionExerciseId squat = SessionExerciseId.newId();
    private final SetEntry first = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8"));
    private final SetEntry second = SetEntry.working(Reps.of(5), Weight.of("100"), Rpe.of("8.5"));

    private WorkoutSession session;
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        session = WorkoutSession.builder(CLIENT, STARTED).exercise(squat, new ExerciseId(UUID.randomUUID())).build();
        history = new CommandHistory();
    }

    @Test
    void anEmptyHistoryHasNothingToUndoOrRedo() {
        assertThat(history.canUndo()).isFalse();
        assertThat(history.canRedo()).isFalse();
        assertThatThrownBy(() -> history.undo(session)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> history.redo(session)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void performExecutesTheCommandAndWritesItDown() {
        var add = new AddSetLogCommand(squat, first);

        history.perform(add, session);

        assertThat(sets()).containsExactly(first);
        assertThat(history.done()).containsExactly(add);
        assertThat(history.canUndo()).isTrue();
    }

    @Test
    void undoReversesTheLatestCommandFirst() {
        var addFirst = new AddSetLogCommand(squat, first);
        var addSecond = new AddSetLogCommand(squat, second);
        history.perform(addFirst, session);
        history.perform(addSecond, session);

        assertThat(history.undo(session)).isEqualTo(addSecond);
        assertThat(sets()).containsExactly(first);
        assertThat(history.undo(session)).isEqualTo(addFirst);
        assertThat(sets()).isEmpty();
        assertThat(history.undone()).containsExactly(addFirst, addSecond);
    }

    @Test
    void redoDoesAgainTheLatestUndoneCommand() {
        var add = new AddSetLogCommand(squat, first);
        history.perform(add, session);
        history.undo(session);

        assertThat(history.redo(session)).isEqualTo(add);

        assertThat(sets()).containsExactly(first);
        assertThat(history.canRedo()).isFalse();
        assertThat(history.done()).containsExactly(add);
    }

    @Test
    void aNewCommandEmptiesTheUndonePile() {
        history.perform(new AddSetLogCommand(squat, first), session);
        history.undo(session);

        history.perform(new AddSetLogCommand(squat, second), session);

        assertThat(history.canRedo()).isFalse();
        assertThat(sets()).containsExactly(second);
    }

    @Test
    void theHistoryTreatsEveryKindOfCommandTheSameWay() {
        var edited = SetEntry.reconstitute(first.id(), Reps.of(3), Weight.of("110"), Rpe.of("9"), false);
        history.perform(new AddSetLogCommand(squat, first), session);
        history.perform(new EditSetLogCommand(squat, first, edited), session);
        history.perform(new RemoveSetLogCommand(squat, edited, 0), session);
        assertThat(sets()).isEmpty();

        history.undo(session);
        assertThat(sets().getFirst().weight()).isEqualTo(Weight.of("110"));
        history.undo(session);
        assertThat(sets().getFirst().weight()).isEqualTo(Weight.of("100"));
        history.undo(session);
        assertThat(sets()).isEmpty();
    }

    @Test
    void onlyThisPackageCanRunACommand() {
        // The commands are public, to be saved; what they run on is not, so other layers cannot execute or undo one.
        for (var type : LogCommand.class.getPermittedSubclasses()) {
            assertThat(type.getDeclaredMethods())
                    .filteredOn(method -> method.getName().equals("execute") || method.getName().equals("undo"))
                    .hasSize(2)
                    .allSatisfy(method -> assertThat(Modifier.isPublic(method.getParameterTypes()[0].getModifiers()))
                            .isFalse());
        }
    }

    private java.util.List<SetEntry> sets() {
        return session.exercises().getFirst().sets();
    }
}
