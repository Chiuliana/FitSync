package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.training.contracts.ExerciseSummary;
import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseRepository;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.Weight;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-04: Training's public view of its catalogue, for the other modules (Coaching, FR-16). */
class ExercisesAdapterTest {

    private static final Exercise SQUAT = Exercise.of(new ExerciseId(UUID.randomUUID()), "Back squat",
            MuscleGroup.QUADRICEPS, Equipment.BARBELL, ExerciseType.COMPOUND, Weight.of("5"));

    private final ExerciseRepository repository = new ExerciseRepository() {
        @Override
        public void save(Exercise exercise) {
        }

        @Override
        public List<Exercise> findAll() {
            return List.of(SQUAT);
        }

        @Override
        public Optional<Exercise> findById(ExerciseId id) {
            return Optional.of(SQUAT).filter(exercise -> exercise.id().equals(id));
        }
    };

    @Test
    void givesTheKnownExercisesOnceWithOnlyJdkTypes() {
        var squat = SQUAT.id().value();

        assertThat(new ExercisesAdapter(repository).find(List.of(squat, UUID.randomUUID(), squat)))
                .containsExactly(new ExerciseSummary(squat, "Back squat", "COMPOUND"));
    }
}
