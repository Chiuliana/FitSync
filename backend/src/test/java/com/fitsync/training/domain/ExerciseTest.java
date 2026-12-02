package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    private static final ExerciseId ID = new ExerciseId(UUID.randomUUID());

    @Test
    void anExerciseKeepsItsCatalogueData() {
        var squat = Exercise.of(ID, "Barbell Back Squat", MuscleGroup.QUADRICEPS, Equipment.BARBELL,
                ExerciseType.COMPOUND, Weight.of("2.5"));

        assertThat(squat.id()).isEqualTo(ID);
        assertThat(squat.name()).isEqualTo("Barbell Back Squat");
        assertThat(squat.muscleGroup()).isEqualTo(MuscleGroup.QUADRICEPS);
        assertThat(squat.equipment()).isEqualTo(Equipment.BARBELL);
        assertThat(squat.type()).isEqualTo(ExerciseType.COMPOUND);
        assertThat(squat.weightStep()).isEqualTo(Weight.of("2.5"));
    }

    @Test
    void theWeightStepMustBeGreaterThanZero() {
        assertThatIllegalArgumentException().isThrownBy(() -> Exercise.of(ID, "Plank", MuscleGroup.CORE,
                Equipment.BODYWEIGHT, ExerciseType.ISOLATION, Weight.of("0")));
    }

    @Test
    void theNameMustNotBeBlank() {
        assertThatIllegalArgumentException().isThrownBy(() -> Exercise.of(ID, " ", MuscleGroup.CORE,
                Equipment.BODYWEIGHT, ExerciseType.ISOLATION, Weight.of("2.5")));
    }

    @Test
    void muscleGroupsAreParsedFromUserInput() {
        assertThat(MuscleGroup.parse("chest")).isEqualTo(Result.success(MuscleGroup.CHEST));
        assertThat(MuscleGroup.parse("arms")).isEqualTo(Result.failure(TrainingErrors.MUSCLE_GROUP_UNKNOWN));
    }
}
