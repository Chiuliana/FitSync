package com.fitsync.training.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.TrainingErrors;
import com.fitsync.training.domain.Weight;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListExercisesHandlerTest {

    private static final Exercise BENCH = exercise("Barbell Bench Press", MuscleGroup.CHEST);
    private static final Exercise SQUAT = exercise("Barbell Back Squat", MuscleGroup.QUADRICEPS);

    /** A fixed catalogue in memory. */
    private final ExerciseRepository catalogue = new ExerciseRepository() {
        @Override
        public void save(Exercise exercise) {
        }

        @Override
        public List<Exercise> findAll() {
            return List.of(SQUAT, BENCH);
        }

        @Override
        public Optional<Exercise> findById(ExerciseId id) {
            return findAll().stream().filter(exercise -> exercise.id().equals(id)).findFirst();
        }
    };

    private final ListExercisesHandler handler = new ListExercisesHandler(catalogue);

    private static Exercise exercise(String name, MuscleGroup muscleGroup) {
        return Exercise.of(new ExerciseId(UUID.randomUUID()), name, muscleGroup, Equipment.BARBELL,
                ExerciseType.COMPOUND, Weight.of("2.5"));
    }

    @Test
    void listsTheWholeCatalogueInPlainTypes() {
        var result = handler.handle(new ListExercisesQuery(null));

        assertThat(result).isEqualTo(Result.success(List.of(
                new ExerciseView(SQUAT.id().value(), "Barbell Back Squat", "QUADRICEPS", "BARBELL", "COMPOUND",
                        new BigDecimal("2.50")),
                new ExerciseView(BENCH.id().value(), "Barbell Bench Press", "CHEST", "BARBELL", "COMPOUND",
                        new BigDecimal("2.50")))));
    }

    @Test
    void listsOnlyTheRequestedMuscleGroup() {
        var result = handler.handle(new ListExercisesQuery("chest"));

        assertThat(result.map(views -> views.stream().map(ExerciseView::name).toList()))
                .isEqualTo(Result.success(List.of("Barbell Bench Press")));
    }

    @Test
    void refusesAnUnknownMuscleGroup() {
        assertThat(handler.handle(new ListExercisesQuery("arms")))
                .isEqualTo(Result.failure(TrainingErrors.MUSCLE_GROUP_UNKNOWN));
    }
}
