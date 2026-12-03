package com.fitsync.training.web;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.ExerciseHistoryView;
import com.fitsync.training.application.ExerciseView;
import com.fitsync.training.application.GetExerciseHistoryHandler;
import com.fitsync.training.application.GetExerciseHistoryQuery;
import com.fitsync.training.application.GetSuggestionHandler;
import com.fitsync.training.application.GetSuggestionQuery;
import com.fitsync.training.application.ListExercisesHandler;
import com.fitsync.training.application.ListExercisesQuery;
import com.fitsync.training.application.SuggestionView;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The exercise catalogue (FR-04), readable by every logged-in user, and a client's history and record on one
 * exercise (FR-08), and their suggestion for the next workout on it (FR-09).
 */
@RestController
@RequestMapping("/api/v1/exercises")
class ExerciseController {

    private final ListExercisesHandler listExercises;
    private final GetExerciseHistoryHandler getHistory;
    private final GetSuggestionHandler getSuggestion;

    ExerciseController(ListExercisesHandler listExercises, GetExerciseHistoryHandler getHistory,
                       GetSuggestionHandler getSuggestion) {
        this.listExercises = listExercises;
        this.getHistory = getHistory;
        this.getSuggestion = getSuggestion;
    }

    /** {@code GET /api/v1/exercises} or {@code GET /api/v1/exercises?muscleGroup=chest}. */
    @GetMapping
    ResponseEntity<?> list(@RequestParam(required = false) String muscleGroup) {
        return switch (listExercises.handle(new ListExercisesQuery(muscleGroup))) {
            case Result.Success<List<ExerciseView>>(List<ExerciseView> exercises) -> ResponseEntity.ok(exercises);
            case Result.Failure<List<ExerciseView>>(DomainError error) -> TrainingProblems.toResponse(error);
        };
    }

    /**
     * {@code GET /api/v1/exercises/{id}/history}: the client's completed workouts with the exercise, the newest first,
     * and their maximum-weight record (FR-08). Clients only; each client sees only their own history (NFR-02). The
     * exercise is the resource named in the URL, so an unknown one is "not found" (404).
     */
    @GetMapping("/{exerciseId}/history")
    @PreAuthorize("hasRole('CLIENT')")
    ResponseEntity<?> history(@AuthenticationPrincipal Jwt token, @PathVariable UUID exerciseId) {
        var query = new GetExerciseHistoryQuery(UUID.fromString(token.getSubject()), exerciseId);
        return switch (getHistory.handle(query)) {
            case Result.Success<ExerciseHistoryView>(ExerciseHistoryView history) -> ResponseEntity.ok(history);
            case Result.Failure<ExerciseHistoryView>(DomainError error) ->
                    TrainingProblems.toResponse(error, HttpStatus.NOT_FOUND);
        };
    }

    /**
     * {@code GET /api/v1/exercises/{id}/suggestion}: the weight and reps the engine proposes for the client's next
     * workout on the exercise (FR-09); the logging screen pre-fills the form with it. Clients only, own suggestions
     * only (NFR-02). 404 for an unknown exercise, and for an exercise the client has not completed yet.
     */
    @GetMapping("/{exerciseId}/suggestion")
    @PreAuthorize("hasRole('CLIENT')")
    ResponseEntity<?> suggestion(@AuthenticationPrincipal Jwt token, @PathVariable UUID exerciseId) {
        var query = new GetSuggestionQuery(UUID.fromString(token.getSubject()), exerciseId);
        return switch (getSuggestion.handle(query)) {
            case Result.Success<SuggestionView>(SuggestionView suggestion) -> ResponseEntity.ok(suggestion);
            case Result.Failure<SuggestionView>(DomainError error) ->
                    TrainingProblems.toResponse(error, HttpStatus.NOT_FOUND);
        };
    }
}
