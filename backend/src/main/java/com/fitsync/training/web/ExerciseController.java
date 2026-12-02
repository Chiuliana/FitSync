package com.fitsync.training.web;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.training.application.ExerciseView;
import com.fitsync.training.application.ListExercisesHandler;
import com.fitsync.training.application.ListExercisesQuery;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The exercise catalogue (FR-04), readable by every logged-in user. */
@RestController
@RequestMapping("/api/v1/exercises")
class ExerciseController {

    private final ListExercisesHandler listExercises;

    ExerciseController(ListExercisesHandler listExercises) {
        this.listExercises = listExercises;
    }

    /** {@code GET /api/v1/exercises} or {@code GET /api/v1/exercises?muscleGroup=chest}. */
    @GetMapping
    ResponseEntity<?> list(@RequestParam(required = false) String muscleGroup) {
        return switch (listExercises.handle(new ListExercisesQuery(muscleGroup))) {
            case Result.Success<List<ExerciseView>>(List<ExerciseView> exercises) -> ResponseEntity.ok(exercises);
            case Result.Failure<List<ExerciseView>>(DomainError error) -> TrainingProblems.toResponse(error);
        };
    }
}
