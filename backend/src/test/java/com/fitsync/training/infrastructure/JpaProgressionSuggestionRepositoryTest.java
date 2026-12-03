package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.NextTarget;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionId;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSession;
import com.fitsync.training.domain.WorkoutSessionId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

/** The progression suggestion adapter against a real PostgreSQL (FR-09). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaProgressionSuggestionRepositoryTest {

    private static final ExerciseId BENCH = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000002"));
    private static final Instant AT = Instant.parse("2026-12-03T18:00:00Z");
    private static final NextTarget HOLD = new NextTarget(Weight.of("100"), Reps.of(5), ProgressionReason.HOLD);
    private static final NextTarget INCREASE =
            new NextTarget(Weight.of("102.5"), Reps.of(5), ProgressionReason.INCREASE);

    @Autowired
    JpaProgressionSuggestionRepository suggestions;

    @Autowired
    JpaWorkoutSessionRepository sessions;

    @Autowired
    TransactionTemplate transaction;

    private final ClientId client = new ClientId(UUID.randomUUID());

    /** A suggestion points to a real workout (foreign key), so the tests save one first. */
    private WorkoutSessionId savedWorkout() {
        var session = WorkoutSession.builder(client, AT.minusSeconds(3600)).completedAt(AT).build();
        sessions.save(session);
        return session.id();
    }

    @Test
    void savesASuggestionAndLoadsItBack() {
        var workout = savedWorkout();
        var suggestion = ProgressionSuggestion.propose(client, BENCH, INCREASE, workout, AT);
        suggestions.save(suggestion);

        var loaded = suggestions.findLatest(client, BENCH).orElseThrow();

        assertThat(loaded.id()).isEqualTo(suggestion.id());
        assertThat(loaded.target()).isEqualTo(INCREASE);
        assertThat(loaded.status()).isEqualTo(SuggestionStatus.PROPOSED);
        assertThat(loaded.basedOn()).isEqualTo(workout);
        assertThat(loaded.createdAt()).isEqualTo(AT);
    }

    /**
     * What the observer does inside the completion's transaction: supersede the old suggestion, then insert the new
     * one. It works only because the adapter writes each save at once (see its {@code save}).
     */
    @Test
    void supersedingAndProposingInOneTransactionKeepsOneProposedSuggestion() {
        var first = ProgressionSuggestion.propose(client, BENCH, HOLD, savedWorkout(), AT);
        suggestions.save(first);
        var secondWorkout = savedWorkout();

        transaction.executeWithoutResult(status -> {
            var previous = suggestions.findLatest(client, BENCH).orElseThrow();
            previous.supersede();
            suggestions.save(previous);
            suggestions.save(ProgressionSuggestion.propose(client, BENCH, INCREASE, secondWorkout,
                    AT.plusSeconds(60)));
        });

        var latest = suggestions.findLatest(client, BENCH).orElseThrow();
        assertThat(latest.target()).isEqualTo(INCREASE);
        assertThat(latest.status()).isEqualTo(SuggestionStatus.PROPOSED);
    }

    @Test
    void theDatabaseRefusesTwoProposedSuggestionsForTheSameExercise() {
        suggestions.save(ProgressionSuggestion.propose(client, BENCH, HOLD, savedWorkout(), AT));
        var forgotToSupersede = ProgressionSuggestion.propose(client, BENCH, INCREASE, savedWorkout(),
                AT.plusSeconds(60));

        assertThatThrownBy(() -> suggestions.save(forgotToSupersede))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void eachClientHasTheirOwnSuggestions() {
        suggestions.save(ProgressionSuggestion.propose(client, BENCH, HOLD, savedWorkout(), AT));

        assertThat(suggestions.findLatest(new ClientId(UUID.randomUUID()), BENCH)).isEmpty();
    }

    @Test
    void aReviewIsStoredWithTheSuggestion() {
        var modified = ProgressionSuggestion.propose(client, BENCH, INCREASE, savedWorkout(), AT);
        modified.modify(Weight.of("100"), Reps.of(6), AT.plusSeconds(60)).orElseThrow();
        suggestions.save(modified);

        var loaded = suggestions.findById(modified.id()).orElseThrow();

        assertThat(loaded.status()).isEqualTo(SuggestionStatus.MODIFIED);
        assertThat(loaded.target()).isEqualTo(INCREASE);
        assertThat(loaded.targetForClient())
                .hasValue(new NextTarget(Weight.of("100"), Reps.of(6), ProgressionReason.INCREASE));
        assertThat(loaded.reviewedAt()).hasValue(AT.plusSeconds(60));
        assertThat(suggestions.findById(ProgressionSuggestionId.newId())).isEmpty();
    }

    @Test
    void theQueueListsOnlyTheseClientsProposedSuggestionsTheOldestFirst() {
        var squat = new ExerciseId(UUID.fromString("e0000000-0000-0000-0000-000000000001"));
        var newer = ProgressionSuggestion.propose(client, BENCH, HOLD, savedWorkout(), AT.plusSeconds(60));
        var older = ProgressionSuggestion.propose(client, squat, HOLD, savedWorkout(), AT);
        var approved = ProgressionSuggestion.propose(client, new ExerciseId(
                UUID.fromString("e0000000-0000-0000-0000-000000000003")), HOLD, savedWorkout(), AT);
        approved.approve(AT.plusSeconds(120)).orElseThrow();
        suggestions.save(newer);
        suggestions.save(older);
        suggestions.save(approved);

        assertThat(suggestions.findProposedByClients(List.of(client, new ClientId(UUID.randomUUID()))))
                .extracting(ProgressionSuggestion::id).containsExactly(older.id(), newer.id());
        assertThat(suggestions.findProposedByClients(List.of())).isEmpty();
    }
}
