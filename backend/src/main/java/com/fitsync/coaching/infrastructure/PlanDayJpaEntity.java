package com.fitsync.coaching.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One row of {@code coaching.plan_day}, with its exercises (FR-16). */
@Entity
@Table(name = "plan_day", schema = "coaching")
class PlanDayJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 50)
    private String name;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "day_id", nullable = false)
    @OrderColumn(name = "position", nullable = false)
    private List<PlanExerciseJpaEntity> exercises = new ArrayList<>();

    /** Required by JPA. */
    protected PlanDayJpaEntity() {
    }

    PlanDayJpaEntity(UUID id, String name, List<PlanExerciseJpaEntity> exercises) {
        this.id = id;
        this.name = name;
        this.exercises = new ArrayList<>(exercises);
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    List<PlanExerciseJpaEntity> getExercises() {
        return exercises;
    }
}
