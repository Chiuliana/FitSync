package com.fitsync.training.application;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.MuscleGroup;
import java.util.List;

/**
 * Lists the exercise catalogue (FR-04). The catalogue has a few dozen exercises, so the filter runs in memory;
 * a database query per filter would add code without a measurable gain.
 */
public final class ListExercisesHandler {

    private final ExerciseRepository exercises;

    public ListExercisesHandler(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    public Result<List<ExerciseView>> handle(ListExercisesQuery query) {
        if (query.muscleGroup() == null) {
            return Result.success(exercises.findAll().stream().map(ExerciseView::of).toList());
        }
        return MuscleGroup.parse(query.muscleGroup()).map(muscleGroup -> exercises.findAll().stream()
                .filter(exercise -> exercise.muscleGroup() == muscleGroup)
                .map(ExerciseView::of)
                .toList());
    }
}
