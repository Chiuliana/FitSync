package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.TrainingFakes.InMemoryExerciseRepository;
import com.fitsync.training.application.TrainingFakes.InMemoryProgressionSuggestionRepository;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.NextTarget;
import com.fitsync.training.domain.ProgressionReason;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.SuggestionStatus;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import com.fitsync.training.domain.WorkoutSessionId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-18, Training's half: the rules of a coach's review and the queue of proposed suggestions. */
class ReviewSuggestionHandlerTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final Exercise BENCH = Exercise.of(new ExerciseId(UUID.randomUUID()), "Barbell Bench Press",
            MuscleGroup.CHEST, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("2.5"));
    private static final Instant AT = Instant.parse("2026-12-08T18:00:00Z");
    private static final Clock CLOCK = Clock.fixed(AT.plusSeconds(3600), ZoneOffset.UTC);

    private final InMemoryProgressionSuggestionRepository suggestions = new InMemoryProgressionSuggestionRepository();
    private final ReviewSuggestionHandler handler =
            new ReviewSuggestionHandler(suggestions, new InMemoryExerciseRepository(BENCH), CLOCK);
    private final ProgressionSuggestion suggestion = ProgressionSuggestion.propose(new ClientId(ANA), BENCH.id(),
            new NextTarget(Weight.of("82.5"), Reps.of(5), ProgressionReason.INCREASE), WorkoutSessionId.newId(), AT);

    ReviewSuggestionHandlerTest() {
        suggestions.save(suggestion);
    }

    @Test
    void aModifiedSuggestionIsSavedWithTheCoachsNumbers() {
        var reviewed = handler.review(request("MODIFY", "80", 6)).orElseThrow();

        assertThat(reviewed.status()).isEqualTo("MODIFIED");
        assertThat(reviewed.weightKg()).isEqualByComparingTo("80");
        assertThat(reviewed.targetReps()).isEqualTo(6);
        assertThat(reviewed.proposedWeightKg()).isEqualByComparingTo("82.5");
        assertThat(reviewed.reviewedAt()).isEqualTo(CLOCK.instant());
        assertThat(suggestions.findById(suggestion.id()).orElseThrow().status()).isEqualTo(SuggestionStatus.MODIFIED);
    }

    @Test
    void approvingAndBlockingNeedNoNumbers() {
        assertThat(handler.review(request("APPROVE", null, null)).orElseThrow().weightKg())
                .isEqualByComparingTo("82.5");

        var other = ProgressionSuggestion.propose(new ClientId(ANA), new ExerciseId(UUID.randomUUID()),
                new NextTarget(Weight.of("100"), Reps.of(5), ProgressionReason.HOLD), WorkoutSessionId.newId(), AT);
        suggestions.save(other);
        var blocked = handler.review(new ReviewSuggestionRequest(ANA, other.id().value(), "BLOCK", null, null))
                .orElseThrow();
        assertThat(blocked.weightKg()).isNull();
        assertThat(blocked.targetReps()).isNull();
    }

    @Test
    void refusesAndSavesNothing() {
        assertThat(handler.review(new ReviewSuggestionRequest(UUID.randomUUID(), suggestion.id().value(), "APPROVE",
                null, null))).isEqualTo(Result.failure(TrainingErrors.SUGGESTION_UNKNOWN));     // another client's
        assertThat(handler.review(new ReviewSuggestionRequest(ANA, UUID.randomUUID(), "APPROVE", null, null)))
                .isEqualTo(Result.failure(TrainingErrors.SUGGESTION_UNKNOWN));
        assertThat(handler.review(new ReviewSuggestionRequest(ANA, null, "APPROVE", null, null)))
                .isEqualTo(Result.failure(TrainingErrors.SUGGESTION_UNKNOWN));
        assertThat(handler.review(request("MAYBE", null, null)))
                .isEqualTo(Result.failure(TrainingErrors.REVIEW_DECISION_UNKNOWN));
        assertThat(handler.review(request("MODIFY", "81", 5)))
                .isEqualTo(Result.failure(TrainingErrors.setWeightNotOnStep(Weight.of("2.5"))));  // the client could not load it
        assertThat(handler.review(request("MODIFY", null, 5)).isSuccess()).isFalse();
        assertThat(handler.review(request("MODIFY", "80", null)).isSuccess()).isFalse();
        assertThat(handler.review(request("MODIFY", "80", 0)).isSuccess()).isFalse();

        assertThat(suggestions.findById(suggestion.id()).orElseThrow().status()).isEqualTo(SuggestionStatus.PROPOSED);
    }

    @Test
    void aSecondReviewIsRefused() {
        handler.review(request("APPROVE", null, null)).orElseThrow();

        assertThat(handler.review(request("BLOCK", null, null)))
                .isEqualTo(Result.failure(TrainingErrors.SUGGESTION_ALREADY_REVIEWED));
    }

    @Test
    void theQueueHoldsOnlyTheseClientsProposedSuggestions() {
        var dans = ProgressionSuggestion.propose(new ClientId(UUID.randomUUID()), BENCH.id(),
                new NextTarget(Weight.of("60"), Reps.of(5), ProgressionReason.HOLD), WorkoutSessionId.newId(), AT);
        suggestions.save(dans);

        assertThat(handler.proposedFor(List.of(new ClientId(ANA)))).extracting(SuggestionView::id)
                .containsExactly(suggestion.id().value());
        handler.review(request("APPROVE", null, null)).orElseThrow();
        assertThat(handler.proposedFor(List.of(new ClientId(ANA)))).isEmpty();
    }

    private ReviewSuggestionRequest request(String decision, String kg, Integer reps) {
        return new ReviewSuggestionRequest(ANA, suggestion.id().value(), decision,
                kg == null ? null : new BigDecimal(kg), reps);
    }
}
