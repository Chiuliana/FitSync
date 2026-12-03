package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.ClientSuggestion;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.contracts.SuggestionSummary;
import com.fitsync.training.contracts.Suggestions;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implements {@link SuggestionReviews} with Training's public {@code Suggestions} contract: Coaching depends on
 * Training, never the other way round. A refusal comes back as Training's code and message, kept as they are.
 */
@Component
class TrainingSuggestionReviews implements SuggestionReviews {

    private final Suggestions suggestions;

    TrainingSuggestionReviews(Suggestions suggestions) {
        this.suggestions = suggestions;
    }

    @Override
    public List<ClientSuggestion> proposedFor(Collection<ClientId> clients) {
        return suggestions.proposedFor(clients.stream().map(ClientId::value).toList()).stream()
                .map(TrainingSuggestionReviews::toCoaching).toList();
    }

    @Override
    public Result<ClientSuggestion> review(ClientId client, UUID suggestionId, String decision, BigDecimal weightKg,
                                           Integer targetReps) {
        var outcome = suggestions.review(client.value(), suggestionId, decision, weightKg, targetReps);
        return outcome.isReviewed()
                ? Result.success(toCoaching(outcome.suggestion()))
                : Result.failure(new DomainError(outcome.errorCode(), outcome.errorMessage()));
    }

    private static ClientSuggestion toCoaching(SuggestionSummary s) {
        return new ClientSuggestion(s.id(), new ClientId(s.clientId()), s.exerciseId(), s.exerciseName(),
                s.proposedWeightKg(), s.proposedReps(), s.reason(), s.status(), s.weightKg(), s.targetReps(),
                s.createdAt(), s.reviewedAt());
    }
}
