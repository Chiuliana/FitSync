package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-18: the coach approves, modifies or blocks a proposed suggestion, once. */
class ProgressionSuggestionReviewTest {

    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final ExerciseId BENCH = new ExerciseId(UUID.randomUUID());
    private static final Instant AT = Instant.parse("2026-12-08T18:00:00Z");
    private static final Instant LATER = AT.plusSeconds(3600);
    private static final NextTarget INCREASE =
            new NextTarget(Weight.of("82.5"), Reps.of(5), ProgressionReason.INCREASE);

    private final ProgressionSuggestion suggestion =
            ProgressionSuggestion.propose(ANA, BENCH, INCREASE, WorkoutSessionId.newId(), AT);

    @Test
    void aProposedSuggestionIsWhatTheClientDoesUntilReviewed() {
        assertThat(suggestion.targetForClient()).hasValue(INCREASE);
        assertThat(suggestion.reviewedAt()).isEmpty();
        assertThat(suggestion.coachTarget()).isEmpty();
        assertThat(suggestion.status().isReviewed()).isFalse();
    }

    @Test
    void approvingKeepsTheEnginesTarget() {
        assertThat(suggestion.approve(LATER)).isEqualTo(Result.success(suggestion));

        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.APPROVED);
        assertThat(suggestion.targetForClient()).hasValue(INCREASE);
        assertThat(suggestion.reviewedAt()).hasValue(LATER);
    }

    @Test
    void modifyingGivesTheClientTheCoachsNumbersAndKeepsTheEngines() {
        suggestion.modify(Weight.of("80"), Reps.of(6), LATER).orElseThrow();

        var coach = new NextTarget(Weight.of("80"), Reps.of(6), ProgressionReason.INCREASE);
        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.MODIFIED);
        assertThat(suggestion.targetForClient()).hasValue(coach);
        assertThat(suggestion.coachTarget()).hasValue(coach);
        assertThat(suggestion.target()).isEqualTo(INCREASE);
    }

    @Test
    void blockingLeavesTheClientWithoutATarget() {
        suggestion.block(LATER).orElseThrow();

        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.BLOCKED);
        assertThat(suggestion.targetForClient()).isEmpty();
        assertThat(suggestion.status().isReviewed()).isTrue();
    }

    @Test
    void aSuggestionIsReviewedOnceAndNeverAfterANewerWorkout() {
        suggestion.approve(LATER).orElseThrow();
        assertThat(suggestion.block(LATER)).isEqualTo(Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED));
        assertThat(suggestion.status()).isEqualTo(SuggestionStatus.APPROVED);

        var old = ProgressionSuggestion.propose(ANA, BENCH, INCREASE, WorkoutSessionId.newId(), AT);
        old.supersede();
        assertThat(old.modify(Weight.of("80"), Reps.of(5), LATER))
                .isEqualTo(Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED));
        assertThat(old.approve(LATER)).isEqualTo(Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED));
    }

    @Test
    void aReviewedSuggestionIsLoadedBackWithItsReview() {
        var coach = new NextTarget(Weight.of("80"), Reps.of(6), ProgressionReason.INCREASE);
        var loaded = ProgressionSuggestion.reconstitute(suggestion.id(), ANA, BENCH, INCREASE, suggestion.basedOn(),
                AT, SuggestionStatus.MODIFIED, coach, LATER);

        assertThat(loaded.targetForClient()).hasValue(coach);
        assertThat(loaded.reviewedAt()).hasValue(LATER);
        assertThatIllegalArgumentException().isThrownBy(() -> ProgressionSuggestion.reconstitute(suggestion.id(),
                ANA, BENCH, INCREASE, suggestion.basedOn(), AT, SuggestionStatus.APPROVED, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> ProgressionSuggestion.reconstitute(suggestion.id(),
                ANA, BENCH, INCREASE, suggestion.basedOn(), AT, SuggestionStatus.PROPOSED, null, LATER));
        assertThatIllegalArgumentException().isThrownBy(() -> ProgressionSuggestion.reconstitute(suggestion.id(),
                ANA, BENCH, INCREASE, suggestion.basedOn(), AT, SuggestionStatus.MODIFIED, null, LATER));
        assertThatIllegalArgumentException().isThrownBy(() -> ProgressionSuggestion.reconstitute(suggestion.id(),
                ANA, BENCH, INCREASE, suggestion.basedOn(), AT, SuggestionStatus.APPROVED, coach, LATER));
    }

    @Test
    void theDecisionIsReadFromText() {
        assertThat(ReviewDecision.parse("modify")).isEqualTo(Result.success(ReviewDecision.MODIFY));
        assertThat(ReviewDecision.parse("maybe")).isEqualTo(Result.failure(TrainingErrors.REVIEW_DECISION_UNKNOWN));
        assertThat(ReviewDecision.parse(null)).isEqualTo(Result.failure(TrainingErrors.REVIEW_DECISION_UNKNOWN));
    }
}
