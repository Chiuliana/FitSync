package com.fitsync.training.infrastructure;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.ReviewSuggestionHandler;
import com.fitsync.training.application.ReviewSuggestionRequest;
import com.fitsync.training.application.SuggestionView;
import com.fitsync.training.contracts.ReviewOutcome;
import com.fitsync.training.contracts.SuggestionSummary;
import com.fitsync.training.contracts.Suggestions;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Training's public {@link Suggestions} contract over the review use case (FR-18). */
@Component
class SuggestionsAdapter implements Suggestions {

    private final ReviewSuggestionHandler reviews;
    private final ExerciseRepository exercises;

    SuggestionsAdapter(ReviewSuggestionHandler reviews, ExerciseRepository exercises) {
        this.reviews = reviews;
        this.exercises = exercises;
    }

    @Override
    public List<SuggestionSummary> proposedFor(Collection<UUID> clientIds) {
        return reviews.proposedFor(clientIds.stream().map(ClientId::new).toList()).stream().map(this::summary)
                .toList();
    }

    @Override
    public ReviewOutcome review(UUID clientId, UUID suggestionId, String decision, BigDecimal weightKg,
                                Integer targetReps) {
        return switch (reviews.review(new ReviewSuggestionRequest(clientId, suggestionId, decision, weightKg,
                targetReps))) {
            case Result.Success<SuggestionView>(SuggestionView reviewed) -> ReviewOutcome.reviewed(summary(reviewed));
            case Result.Failure<SuggestionView>(var error) -> ReviewOutcome.refused(error.code(), error.message());
        };
    }

    private SuggestionSummary summary(SuggestionView view) {
        var name = exercises.findById(new ExerciseId(view.exerciseId())).map(Exercise::name).orElse(null);
        return new SuggestionSummary(view.id(), view.clientId(), view.exerciseId(), name, view.proposedWeightKg(),
                view.proposedReps(), view.reason(), view.status(), view.weightKg(), view.targetReps(),
                view.createdAt(), view.reviewedAt());
    }
}
