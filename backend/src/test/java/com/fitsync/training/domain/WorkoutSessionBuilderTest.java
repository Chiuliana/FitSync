package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The test of the Builder pattern (FR-05): a session tree is assembled step by step, and only valid trees are built. */
class WorkoutSessionBuilderTest {

    private static final ClientId CLIENT = new ClientId(UUID.randomUUID());
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");
    private static final ExerciseId SQUAT = new ExerciseId(UUID.randomUUID());
    private static final ExerciseId LEG_PRESS = new ExerciseId(UUID.randomUUID());

    @Test
    void buildsTheWholeTreeWithSetsUnderTheExerciseAddedBeforeThem() {
        var session = WorkoutSession.builder(CLIENT, STARTED)
                .notes("Leg day")
                .exercise(SQUAT)
                    .warmupSet(Reps.of(10), Weight.of("60"))
                    .workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
                .exercise(LEG_PRESS)
                    .workingSet(Reps.of(12), Weight.of("180"), Rpe.of("8.5"))
                .build();

        assertThat(session.clientId()).isEqualTo(CLIENT);
        assertThat(session.startedAt()).isEqualTo(STARTED);
        assertThat(session.notes()).contains("Leg day");
        assertThat(session.exercises()).extracting(SessionExercise::exerciseId).containsExactly(SQUAT, LEG_PRESS);

        var squatSets = session.exercises().getFirst().sets();
        assertThat(squatSets).extracting(SetEntry::isWarmup).containsExactly(true, false);
        assertThat(squatSets.get(1).weight()).isEqualTo(Weight.of("100"));
        assertThat(session.exercises().get(1).sets()).singleElement()
                .extracting(SetEntry::reps).isEqualTo(Reps.of(12));
    }

    @Test
    void optionalPartsHaveSensibleDefaults() {
        var session = WorkoutSession.builder(CLIENT, STARTED).build();

        assertThat(session.id()).isNotNull();
        assertThat(session.notes()).isEmpty();
        assertThat(session.isCompleted()).isFalse();
        assertThat(session.exercises()).isEmpty();
    }

    @Test
    void rebuildsAnExistingSessionWithItsIds() {
        var sessionId = WorkoutSessionId.newId();
        var exerciseId = SessionExerciseId.newId();
        var setId = SetEntryId.newId();
        var completed = STARTED.plusSeconds(3600);

        var session = WorkoutSession.builder(CLIENT, STARTED)
                .id(sessionId)
                .completedAt(completed)
                .exercise(exerciseId, SQUAT)
                    .set(SetEntry.reconstitute(setId, Reps.of(5), Weight.of("100"), Rpe.of("8"), false))
                .build();

        assertThat(session.id()).isEqualTo(sessionId);
        assertThat(session.completedAt()).contains(completed);
        assertThat(session.exercises().getFirst().id()).isEqualTo(exerciseId);
        assertThat(session.exercises().getFirst().sets().getFirst().id()).isEqualTo(setId);
    }

    @Test
    void aSetCannotComeBeforeAnyExercise() {
        var builder = WorkoutSession.builder(CLIENT, STARTED);

        assertThatIllegalStateException()
                .isThrownBy(() -> builder.workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8")));
    }

    @Test
    void aBuilderBuildsOnlyOneSession() {
        var builder = WorkoutSession.builder(CLIENT, STARTED).exercise(SQUAT);
        builder.build();

        assertThatIllegalStateException().isThrownBy(builder::build);
    }

    @Test
    void theSessionRulesAreCheckedWhenBuilding() {
        assertThatIllegalArgumentException().isThrownBy(() -> WorkoutSession.builder(CLIENT, STARTED)
                .completedAt(STARTED.minusSeconds(1)).build());
        assertThatIllegalArgumentException().isThrownBy(() -> WorkoutSession.builder(CLIENT, STARTED)
                .notes("x".repeat(WorkoutSession.MAX_NOTES_LENGTH + 1)).build());
    }

    @Test
    void blankNotesMeanNoNotes() {
        var session = WorkoutSession.builder(CLIENT, STARTED).notes("   ").build();

        assertThat(session.notes()).isEmpty();
    }
}
