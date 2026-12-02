package com.fitsync.training.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.AddExerciseCommand;
import com.fitsync.training.application.AddSetCommand;
import com.fitsync.training.application.GetWorkoutHandler;
import com.fitsync.training.application.GetWorkoutQuery;
import com.fitsync.training.application.StartWorkoutCommand;
import com.fitsync.training.application.WorkoutView;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Workout logging (FR-05), for clients only (FR-02; specification, section 10). The client is always the {@code sub}
 * of the verified access token, so a client can only see and change their own workouts (NFR-02).
 * <p>
 * Every change answers with the whole workout as it was saved.
 */
@RestController
@RequestMapping("/api/v1/workouts")
@PreAuthorize("hasRole('CLIENT')")
class WorkoutController {

    record StartWorkoutRequest(String notes) {
    }

    record AddExerciseRequest(UUID exerciseId) {
    }

    /**
     * {@code warmup} is a {@code Boolean} so it may be left out: a missing value means a working set. (With a
     * primitive {@code boolean}, Jackson 3 refuses a request that leaves it out.)
     */
    record AddSetRequest(UUID sessionExerciseId, Integer reps, BigDecimal weightKg, BigDecimal rpe, Boolean warmup) {
    }

    private final CommandDispatcher commands;
    private final GetWorkoutHandler getWorkout;

    WorkoutController(CommandDispatcher commands, GetWorkoutHandler getWorkout) {
        this.commands = commands;
        this.getWorkout = getWorkout;
    }

    /** {@code POST /api/v1/workouts}: starts a workout now; the body (with optional notes) may be left out. */
    @PostMapping
    ResponseEntity<?> start(@AuthenticationPrincipal Jwt token,
                            @RequestBody(required = false) StartWorkoutRequest request) {
        String notes = request == null ? null : request.notes();
        return switch (commands.dispatch(new StartWorkoutCommand(clientId(token), notes))) {
            case Result.Success<WorkoutView>(WorkoutView workout) ->
                    ResponseEntity.created(URI.create("/api/v1/workouts/" + workout.id())).body(workout);
            case Result.Failure<WorkoutView>(DomainError error) -> TrainingProblems.toResponse(error);
        };
    }

    /** {@code GET /api/v1/workouts/{id}}. */
    @GetMapping("/{workoutId}")
    ResponseEntity<?> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId) {
        return toResponse(getWorkout.handle(new GetWorkoutQuery(clientId(token), workoutId)), HttpStatus.OK);
    }

    /** {@code POST /api/v1/workouts/{id}/exercises}: adds a catalogue exercise at the end of the workout. */
    @PostMapping("/{workoutId}/exercises")
    ResponseEntity<?> addExercise(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId,
                                  @RequestBody AddExerciseRequest request) {
        var command = new AddExerciseCommand(clientId(token), workoutId, request.exerciseId());
        return toResponse(commands.dispatch(command), HttpStatus.CREATED);
    }

    /** {@code POST /api/v1/workouts/{id}/sets}: logs a set of one exercise of the workout. */
    @PostMapping("/{workoutId}/sets")
    ResponseEntity<?> addSet(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId,
                             @RequestBody AddSetRequest request) {
        var command = new AddSetCommand(clientId(token), workoutId, request.sessionExerciseId(), request.reps(),
                request.weightKg(), request.rpe(), Boolean.TRUE.equals(request.warmup()));
        return toResponse(commands.dispatch(command), HttpStatus.CREATED);
    }

    private static UUID clientId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }

    private static ResponseEntity<?> toResponse(Result<WorkoutView> result, HttpStatus success) {
        return switch (result) {
            case Result.Success<WorkoutView>(WorkoutView workout) -> ResponseEntity.status(success).body(workout);
            case Result.Failure<WorkoutView>(DomainError error) -> TrainingProblems.toResponse(error);
        };
    }
}
