package com.fitsync.training.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One row of {@code training.progression_suggestion} (FR-09). */
@Entity
@Table(name = "progression_suggestion", schema = "training")
class ProgressionSuggestionJpaEntity {

    @Id
    private UUID id;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(nullable = false, length = 20)
    private String reason;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "coach_weight_kg", precision = 6, scale = 2)
    private BigDecimal coachWeightKg;

    @Column(name = "coach_target_reps")
    private Integer coachTargetReps;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    /** Required by JPA. */
    protected ProgressionSuggestionJpaEntity() {
    }

    ProgressionSuggestionJpaEntity(UUID id, UUID clientId, UUID exerciseId, BigDecimal weightKg, int targetReps,
                                   String reason, String status, UUID sessionId, Instant createdAt,
                                   BigDecimal coachWeightKg, Integer coachTargetReps, Instant reviewedAt) {
        this.id = id;
        this.clientId = clientId;
        this.exerciseId = exerciseId;
        this.weightKg = weightKg;
        this.targetReps = targetReps;
        this.reason = reason;
        this.status = status;
        this.sessionId = sessionId;
        this.createdAt = createdAt;
        this.coachWeightKg = coachWeightKg;
        this.coachTargetReps = coachTargetReps;
        this.reviewedAt = reviewedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getClientId() {
        return clientId;
    }

    UUID getExerciseId() {
        return exerciseId;
    }

    BigDecimal getWeightKg() {
        return weightKg;
    }

    int getTargetReps() {
        return targetReps;
    }

    String getReason() {
        return reason;
    }

    String getStatus() {
        return status;
    }

    UUID getSessionId() {
        return sessionId;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    BigDecimal getCoachWeightKg() {
        return coachWeightKg;
    }

    Integer getCoachTargetReps() {
        return coachTargetReps;
    }

    Instant getReviewedAt() {
        return reviewedAt;
    }
}
