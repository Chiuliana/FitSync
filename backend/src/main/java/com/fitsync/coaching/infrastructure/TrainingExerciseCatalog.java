package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ExerciseCatalog;
import com.fitsync.coaching.domain.ExerciseId;
import com.fitsync.training.contracts.ExerciseSummary;
import com.fitsync.training.contracts.Exercises;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Adapter: implements Coaching's {@link ExerciseCatalog} port by asking Training's public {@link Exercises} contract. */
@Component
class TrainingExerciseCatalog implements ExerciseCatalog {

    private final Exercises exercises;

    TrainingExerciseCatalog(Exercises exercises) {
        this.exercises = exercises;
    }

    @Override
    public Set<ExerciseId> unknownAmong(Set<ExerciseId> ids) {
        var found = exercises.find(ids.stream().map(ExerciseId::value).toList()).stream()
                .map(ExerciseSummary::id).collect(Collectors.toSet());
        Set<ExerciseId> unknown = new LinkedHashSet<>();
        ids.stream().filter(id -> !found.contains(id.value())).forEach(unknown::add);
        return unknown;
    }
}
