package com.fitsync.training.infrastructure;

import com.fitsync.training.domain.Equipment;
import com.fitsync.training.domain.Exercise;
import com.fitsync.training.domain.ExerciseId;
import com.fitsync.training.domain.ExerciseType;
import com.fitsync.training.domain.MuscleGroup;
import com.fitsync.training.domain.Weight;

/**
 * Converts a catalogue row into the domain {@link Exercise}. Only this direction exists: the catalogue is
 * read-only in Phase 1, so nothing is ever written back.
 */
final class ExerciseMapper {

    static Exercise toDomain(ExerciseJpaEntity entity) {
        return Exercise.of(
                new ExerciseId(entity.getId()),
                entity.getName(),
                MuscleGroup.valueOf(entity.getMuscleGroup()),
                Equipment.valueOf(entity.getEquipment()),
                ExerciseType.valueOf(entity.getType()),
                new Weight(entity.getWeightStepKg()));
    }

    private ExerciseMapper() {
    }
}
