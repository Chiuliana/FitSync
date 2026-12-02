package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.Rpe;
import com.fitsync.training.domain.SessionExercise;
import com.fitsync.training.domain.SetEntry;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** The workout session adapter against a real PostgreSQL, with the schema from the Training migrations (FR-05). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaWorkoutSessionRepositoryTest {

    /** Seeded catalogue exercises (training/V2): the foreign key needs real ones. */
    private static final ExerciseId SQUAT = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));
    private static final ExerciseId BENCH = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000002"));
    private static final Instant STARTED = Instant.parse("2026-12-02T17:00:00Z");

    @Autowired
    JpaWorkoutSessionRepository sessions;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcTemplate jdbc;

    private final ClientId client = new ClientId(UUID.randomUUID());

    @Test
    void aWholeSessionComesBackWithItsIdsValuesAndOrder() {
        var session = WorkoutSession.builder(client, STARTED)
                .notes("Leg day")
                .exercise(SQUAT)
                    .warmupSet(Reps.of(10), Weight.of("60"))
                    .workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
                    .workingSet(Reps.of(5), Weight.of("102.5"), Rpe.of("9.5"))
                .exercise(BENCH)
                    .workingSet(Reps.of(8), Weight.of("70"), Rpe.of("7"))
                .build();

        sessions.save(session);
        var loaded = sessions.findById(session.id()).orElseThrow();

        assertThat(loaded.id()).isEqualTo(session.id());
        assertThat(loaded.isOwnedBy(client)).isTrue();
        assertThat(loaded.startedAt()).isEqualTo(STARTED);
        assertThat(loaded.notes()).contains("Leg day");
        assertThat(loaded.isCompleted()).isFalse();
        assertThat(loaded.exercises()).extracting(SessionExercise::id)
                .containsExactlyElementsOf(session.exercises().stream().map(SessionExercise::id).toList());
        var squatSets = loaded.exercises().getFirst().sets();
        assertThat(squatSets).extracting(SetEntry::id)
                .containsExactlyElementsOf(session.exercises().getFirst().sets().stream().map(SetEntry::id).toList());
        assertThat(squatSets).extracting(SetEntry::weight)
                .containsExactly(Weight.of("60"), Weight.of("100"), Weight.of("102.5"));
        assertThat(squatSets.getFirst().rpe()).isEmpty();
        assertThat(squatSets.get(2).rpe()).contains(Rpe.of("9.5"));
    }

    @Test
    void aCompletedSessionKeepsItsCompletionTime() {
        var completed = STARTED.plusSeconds(3600);
        var session = WorkoutSession.builder(client, STARTED).completedAt(completed).build();

        sessions.save(session);

        assertThat(sessions.findById(session.id()).orElseThrow().completedAt()).contains(completed);
    }

    @Test
    void changesLoadedForChangeAreSavedInTheSameTransaction() {
        var session = WorkoutSession.builder(client, STARTED).exercise(BENCH).build();
        sessions.save(session);
        var exerciseId = session.exercises().getFirst().id();

        transaction.executeWithoutResult(_ -> {
            var forChange = sessions.findForChange(session.id()).orElseThrow();
            forChange.addSet(exerciseId, SetEntry.working(Reps.of(8), Weight.of("70"), Rpe.of("8")));
            forChange.addExercise(SQUAT);
            sessions.save(forChange);
        });

        var loaded = sessions.findById(session.id()).orElseThrow();
        assertThat(loaded.exercises()).hasSize(2);
        assertThat(loaded.exercises().getFirst().sets()).hasSize(1);
    }

    @Test
    void setsThatAreNoLongerInTheSessionAreDeleted() {
        var kept = SetEntry.working(Reps.of(8), Weight.of("70"), Rpe.of("8"));
        var session = WorkoutSession.builder(client, STARTED)
                .exercise(BENCH).set(kept).workingSet(Reps.of(8), Weight.of("72.5"), Rpe.of("9"))
                .build();
        sessions.save(session);

        // The same session (same ids) with only the first set, as undo (FR-07) will produce it.
        var withOneSet = WorkoutSession.builder(client, STARTED)
                .id(session.id())
                .exercise(session.exercises().getFirst().id(), BENCH).set(kept)
                .build();
        sessions.save(withOneSet);

        assertThat(sessions.findById(session.id()).orElseThrow().exercises().getFirst().sets())
                .containsExactly(kept);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM training.set_entry se "
                + "JOIN training.session_exercise sx ON sx.id = se.session_exercise_id WHERE sx.session_id = ?",
                Integer.class, session.id().value())).isEqualTo(1);
    }

    @Test
    void loadingForChangeNeedsATransaction() {
        var session = WorkoutSession.builder(client, STARTED).build();
        sessions.save(session);

        assertThatThrownBy(() -> sessions.findForChange(session.id()))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void anUnknownIdFindsNothing() {
        assertThat(sessions.findById(WorkoutSessionId.newId())).isEmpty();
        Optional<WorkoutSession> forChange = transaction.execute(_ -> sessions.findForChange(WorkoutSessionId.newId()));
        assertThat(forChange).isEmpty();
    }
}
