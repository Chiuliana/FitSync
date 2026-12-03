package com.fitsync.training.infrastructure;

import com.fitsync.training.contracts.ExerciseSummary;
import com.fitsync.training.contracts.Exercises;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Training's public {@link Exercises} contract over the catalogue (FR-04). */
@Component
class ExercisesAdapter implements Exercises {

    private final ExerciseRepository exercises;

    ExercisesAdapter(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    @Override
    public List<ExerciseSummary> find(Collection<UUID> ids) {
        return ids.stream().distinct()
                .map(id -> exercises.findById(new ExerciseId(id)))
                .flatMap(Optional::stream)
                .map(exercise -> new ExerciseSummary(exercise.id().value(), exercise.name(), exercise.type().name()))
                .toList();
    }
}
