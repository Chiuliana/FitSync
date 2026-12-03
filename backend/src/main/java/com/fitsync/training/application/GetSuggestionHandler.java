package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ProgressionSuggestionRepository;
import com.fitsync.training.domain.TrainingErrors;

/**
 * Reads the client's suggestion for the next workout on one exercise (FR-09): the newest one. Only the client's own
 * suggestions are read (NFR-02): the client comes from the token, never from the request.
 */
public final class GetSuggestionHandler {

    private final ProgressionSuggestionRepository suggestions;
    private final ExerciseRepository exercises;

    public GetSuggestionHandler(ProgressionSuggestionRepository suggestions, ExerciseRepository exercises) {
        this.suggestions = suggestions;
        this.exercises = exercises;
    }

    public Result<SuggestionView> handle(GetSuggestionQuery query) {
        if (query.exerciseId() == null || exercises.findById(new ExerciseId(query.exerciseId())).isEmpty()) {
            return Result.failure(TrainingErrors.EXERCISE_NOT_FOUND);
        }
        return suggestions.findLatest(new ClientId(query.clientId()), new ExerciseId(query.exerciseId()))
                .map(suggestion -> Result.success(SuggestionView.of(suggestion)))
                .orElseGet(() -> Result.failure(TrainingErrors.SUGGESTION_NOT_FOUND));
    }
}
