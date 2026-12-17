package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ProgressionSuggestion;
import com.fitsync.training.domain.ProgressionSuggestionId;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.Reps;
import com.fitsync.training.domain.ReviewDecision;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * The coach's side of progression suggestions (FR-18), reached by Coaching through {@code training.contracts}: the
 * proposed suggestions of the coach's clients, and the review of one. The rules stay in Training: only a proposed
 * suggestion is reviewed, once, and a modified weight must be on the exercise's step, or the client could not log
 * it. Runs inside the caller's transaction.
 */
public final class ReviewSuggestionHandler {

    private final ProgressionSuggestionRepository suggestions;
    private final ExerciseRepository exercises;
    private final Clock clock;

    public ReviewSuggestionHandler(ProgressionSuggestionRepository suggestions, ExerciseRepository exercises,
                                   Clock clock) {
        this.suggestions = suggestions;
        this.exercises = exercises;
        this.clock = clock;
    }

    public List<SuggestionView> proposedFor(Collection<ClientId> clients) {
        return suggestions.findProposedByClients(clients).stream().map(SuggestionView::of).toList();
    }

    public Result<SuggestionView> review(ReviewSuggestionRequest request) {
        var found = request.suggestionId() == null ? Optional.<ProgressionSuggestion>empty()
                : suggestions.findForChange(new ProgressionSuggestionId(request.suggestionId()))
                        .filter(suggestion -> suggestion.clientId().equals(new ClientId(request.clientId())));
        if (found.isEmpty()) {
            return Result.failure(TrainingErrors.SUGGESTION_UNKNOWN);
        }
        var suggestion = found.get();
        return ReviewDecision.parse(request.decision())
                .flatMap(decision -> switch (decision) {
                    case APPROVE -> suggestion.approve(clock.instant());
                    case BLOCK -> suggestion.block(clock.instant());
                    case MODIFY -> modify(suggestion, request);
                })
                .map(reviewed -> {
                    suggestions.save(reviewed);
                    return SuggestionView.of(reviewed);
                });
    }

    private Result<ProgressionSuggestion> modify(ProgressionSuggestion suggestion, ReviewSuggestionRequest request) {
        var step = exercises.findById(suggestion.exerciseId()).orElseThrow().weightStep();
        return Weight.parse(request.weightKg())
                .flatMap(weight -> weight.isMultipleOf(step)
                        ? Result.success(weight)
                        : Result.<Weight>failure(TrainingErrors.setWeightNotOnStep(step)))
                .flatMap(weight -> Reps.parse(request.targetReps())
                        .flatMap(reps -> suggestion.modify(weight, reps, clock.instant())));
    }
}
