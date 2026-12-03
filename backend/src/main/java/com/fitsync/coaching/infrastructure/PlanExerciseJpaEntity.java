package com.fitsync.coaching.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** One row of {@code coaching.plan_exercise} (FR-16). */
@Entity
@Table(name = "plan_exercise", schema = "coaching")
class PlanExerciseJpaEntity {

    @Id
    private UUID id;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(nullable = false)
    private short sets;

    @Column(name = "min_reps", nullable = false)
    private short minReps;

    @Column(name = "max_reps", nullable = false)
    private short maxReps;

    /** Required by JPA. */
    protected PlanExerciseJpaEntity() {
    }

    PlanExerciseJpaEntity(UUID id, UUID exerciseId, int sets, int minReps, int maxReps) {
        this.id = id;
        this.exerciseId = exerciseId;
        this.sets = (short) sets;
        this.minReps = (short) minReps;
        this.maxReps = (short) maxReps;
    }

    UUID getId() {
        return id;
    }

    UUID getExerciseId() {
        return exerciseId;
    }

    int getSets() {
        return sets;
    }

    int getMinReps() {
        return minReps;
    }

    int getMaxReps() {
        return maxReps;
    }
}
