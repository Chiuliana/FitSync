package com.fitsync.training.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** The database shape of an exercise: one row of {@code training.exercise}. {@link ExerciseMapper} converts it. */
@Entity
@Table(name = "exercise", schema = "training")
class ExerciseJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "muscle_group", nullable = false, length = 10)
    private String muscleGroup;

    @Column(nullable = false, length = 10)
    private String equipment;

    @Column(nullable = false, length = 9)
    private String type;

    @Column(name = "weight_step_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightStepKg;

    /** Required by JPA. */
    protected ExerciseJpaEntity() {
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    String getMuscleGroup() {
        return muscleGroup;
    }

    String getEquipment() {
        return equipment;
    }

    String getType() {
        return type;
    }

    BigDecimal getWeightStepKg() {
        return weightStepKg;
    }
}
