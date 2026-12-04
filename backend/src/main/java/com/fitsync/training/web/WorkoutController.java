package com.fitsync.training.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.AddExerciseCommand;
import com.fitsync.training.application.AddSetCommand;
import com.fitsync.training.application.CompleteWorkoutCommand;
import com.fitsync.training.application.EditSetCommand;
import com.fitsync.training.application.GetWorkoutHandler;
import com.fitsync.training.application.GetWorkoutHistoryHandler;
import com.fitsync.training.application.GetWorkoutHistoryQuery;
import com.fitsync.training.application.GetWorkoutQuery;
import com.fitsync.training.application.RedoCommand;
import com.fitsync.training.application.RemoveSetCommand;
import com.fitsync.training.application.StartWorkoutCommand;
import com.fitsync.training.application.UndoCommand;
import com.fitsync.training.application.WorkoutView;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Workout logging (FR-05) with undo and redo (FR-07), for clients only (FR-02; specification, section 10). The client is always the {@code sub}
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

    /** The new values of a set; a missing {@code warmup} means a working set, as in {@link AddSetRequest}. */
    record EditSetRequest(Integer reps, BigDecimal weightKg, BigDecimal rpe, Boolean warmup) {
    }

    private final CommandDispatcher commands;
    private final GetWorkoutHandler getWorkout;
    private final GetWorkoutHistoryHandler getHistory;

    WorkoutController(CommandDispatcher commands, GetWorkoutHandler getWorkout, GetWorkoutHistoryHandler getHistory) {
        this.commands = commands;
        this.getWorkout = getWorkout;
        this.getHistory = getHistory;
    }

    /** {@code GET /api/v1/workouts?days=90}: the client's completed workouts, newest first, with exercises and sets. */
    @GetMapping
    List<WorkoutView> history(@AuthenticationPrincipal Jwt token,
                              @RequestParam(defaultValue = "" + GetWorkoutHistoryHandler.DEFAULT_DAYS) int days) {
        return getHistory.handle(new GetWorkoutHistoryQuery(clientId(token), days));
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

    /** {@code PUT /api/v1/workouts/{id}/sets/{setId}}: changes a set's values; it can be undone (FR-07). */
    @PutMapping("/{workoutId}/sets/{setId}")
    ResponseEntity<?> editSet(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId,
                              @PathVariable UUID setId, @RequestBody EditSetRequest request) {
        var command = new EditSetCommand(clientId(token), workoutId, setId, request.reps(), request.weightKg(),
                request.rpe(), Boolean.TRUE.equals(request.warmup()));
        return toResponse(commands.dispatch(command), HttpStatus.OK);
    }

    /**
     * {@code DELETE /api/v1/workouts/{id}/sets/{setId}}: removes a set; it can be undone (FR-07). It answers with the
     * workout (200), not an empty 204, so the screen gets the new {@code canUndo} at once.
     */
    @DeleteMapping("/{workoutId}/sets/{setId}")
    ResponseEntity<?> removeSet(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId,
                                @PathVariable UUID setId) {
        return toResponse(commands.dispatch(new RemoveSetCommand(clientId(token), workoutId, setId)), HttpStatus.OK);
    }

    /** {@code POST /api/v1/workouts/{id}/undo}: undoes the latest set change (FR-07). */
    @PostMapping("/{workoutId}/undo")
    ResponseEntity<?> undo(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId) {
        return toResponse(commands.dispatch(new UndoCommand(clientId(token), workoutId)), HttpStatus.OK);
    }

    /** {@code POST /api/v1/workouts/{id}/redo}: redoes the latest undone set change (FR-07). */
    @PostMapping("/{workoutId}/redo")
    ResponseEntity<?> redo(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId) {
        return toResponse(commands.dispatch(new RedoCommand(clientId(token), workoutId)), HttpStatus.OK);
    }

    /**
     * {@code POST /api/v1/workouts/{id}/complete}: completes the workout now (FR-05). From then on it cannot change,
     * and the progression engine reads it (FR-09).
     */
    @PostMapping("/{workoutId}/complete")
    ResponseEntity<?> complete(@AuthenticationPrincipal Jwt token, @PathVariable UUID workoutId) {
        return toResponse(commands.dispatch(new CompleteWorkoutCommand(clientId(token), workoutId)), HttpStatus.OK);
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
