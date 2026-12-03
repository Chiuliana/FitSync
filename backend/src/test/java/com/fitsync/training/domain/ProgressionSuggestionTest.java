package com.fitsync.training.domain;

import static com.fitsync.training.domain.ProgressionFixtures.target;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-09: the saved suggestion, its event and its status. */
class ProgressionSuggestionTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());
    private static final WorkoutSessionId WORKOUT = WorkoutSessionId.newId();
    private static final Instant AT = Instant.parse("2026-12-03T18:00:00Z");
    private static final NextTarget INCREASE = target("102.5", 5, ProgressionReason.INCREASE);

    @Test
    void aNewSuggestionIsProposedAndAnnounced() {
        var suggestion = ProgressionSuggestion.propose(ANA, BENCH, INCREASE, WORKOUT, AT);

        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.PROPOSED);
        assertThat(suggestion.target()).isEqualTo(INCREASE);
        assertThat(suggestion.basedOn()).isEqualTo(WORKOUT);
        assertThat(suggestion.createdAt()).isEqualTo(AT);
        assertThat(suggestion.pullDomainEvents())
                .containsExactly(new ProgressionSuggested(suggestion.id(), ANA, BENCH, INCREASE, AT));
    }

    @Test
    void aProposedSuggestionIsSupersededOnlyOnce() {
        var suggestion = ProgressionSuggestion.propose(ANA, BENCH, INCREASE, WORKOUT, AT);

        assertThat(suggestion.supersede()).isTrue();
        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.SUPERSEDED);
        assertThat(suggestion.supersede()).isFalse();
        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.SUPERSEDED);
    }

    @Test
    void aLoadedSuggestionAnnouncesNothing() {
        var id = ProgressionSuggestionId.newId();
        var loaded = ProgressionSuggestion.reconstitute(id, ANA, BENCH, INCREASE, WORKOUT, AT,
                SuggestionStatus.SUPERSEDED);

        assertThat(loaded.id()).isEqualTo(id);
        assertThat(loaded.clientId()).isEqualTo(ANA);
        assertThat(loaded.exerciseId()).isEqualTo(BENCH);
        assertThat(loaded.status()).isEqualTo(SuggestionStatus.SUPERSEDED);
        assertThat(loaded.pullDomainEvents()).isEmpty();
    }

    @Test
    void compoundExercisesProgressLinearlyAndIsolationExercisesByDoubleProgression() {
        assertThat(DefaultProgressionStrategy.forExercise(ProgressionFixtures.BENCH))
                .isInstanceOf(LinearProgression.class);
        assertThat(DefaultProgressionStrategy.forExercise(ProgressionFixtures.CABLE_FLY))
                .isInstanceOf(DoubleProgression.class);
    }
}
