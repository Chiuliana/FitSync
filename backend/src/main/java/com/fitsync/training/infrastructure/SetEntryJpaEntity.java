package com.fitsync.training.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** One row of {@code training.set_entry}: a logged set. */
@Entity
@Table(name = "set_entry", schema = "training")
class SetEntryJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_exercise_id", nullable = false)
    private SessionExerciseJpaEntity sessionExercise;

    @Column(nullable = false)
    private short position;

    @Column(nullable = false)
    private short reps;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(precision = 3, scale = 1)
    private BigDecimal rpe;

    @Column(nullable = false)
    private boolean warmup;

    /** Required by JPA. */
    protected SetEntryJpaEntity() {
    }

    SetEntryJpaEntity(UUID id, SessionExerciseJpaEntity sessionExercise, short position, short reps,
                      BigDecimal weightKg, BigDecimal rpe, boolean warmup) {
        this.id = id;
        this.sessionExercise = sessionExercise;
        this.position = position;
        this.reps = reps;
        this.weightKg = weightKg;
        this.rpe = rpe;
        this.warmup = warmup;
    }

    UUID getId() {
        return id;
    }

    short getReps() {
        return reps;
    }

    BigDecimal getWeightKg() {
        return weightKg;
    }

    BigDecimal getRpe() {
        return rpe;
    }

    boolean isWarmup() {
        return warmup;
    }
}
