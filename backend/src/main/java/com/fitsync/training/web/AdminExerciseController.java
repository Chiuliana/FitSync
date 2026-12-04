package com.fitsync.training.web;

import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.ExerciseView;
import com.fitsync.training.application.SaveExerciseCommand;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-29: the administrator's exercise catalogue. Everyone reads it through {@code GET /api/v1/exercises}. */
@RestController
@RequestMapping("/api/v1/admin/exercises")
@PreAuthorize("hasRole('ADMIN')")
class AdminExerciseController {

    record ExerciseRequest(String name, String muscleGroup, String equipment, String type, BigDecimal weightStepKg) {
    }

    private final CommandDispatcher commands;

    AdminExerciseController(CommandDispatcher commands) {
        this.commands = commands;
    }

    @PostMapping
    ResponseEntity<?> add(@RequestBody ExerciseRequest request) {
        return answer(save(null, request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> change(@PathVariable UUID id, @RequestBody ExerciseRequest request) {
        return answer(save(id, request), HttpStatus.OK);
    }

    private Result<ExerciseView> save(UUID id, ExerciseRequest request) {
        return commands.dispatch(new SaveExerciseCommand(id, request.name(), request.muscleGroup(),
                request.equipment(), request.type(), request.weightStepKg()));
    }

    private static ResponseEntity<?> answer(Result<ExerciseView> result, HttpStatus success) {
        return switch (result) {
            case Result.Success<ExerciseView>(ExerciseView view) -> ResponseEntity.status(success).body(view);
            // here an unknown id is the resource itself (404); in a workout it is a bad reference (400)
            case Result.Failure<ExerciseView>(DomainError error) when error.code().equals("training.exercise.not-found") ->
                    TrainingProblems.toResponse(error, HttpStatus.NOT_FOUND);
            case Result.Failure<ExerciseView>(DomainError error) -> TrainingProblems.toResponse(error);
        };
    }
}
