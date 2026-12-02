package com.fitsync.training.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The database shape of a workout session: one row of {@code training.workout_session} with its exercises.
 * {@link WorkoutSessionMapper} converts it to and from the domain's {@code WorkoutSession}.
 * <p>
 * {@code cascade = ALL} saves the exercises (and, through them, the sets) together with the session;
 * {@code orphanRemoval} deletes the rows of the ones that are no longer in the list.
 */
@Entity
@Table(name = "workout_session", schema = "training")
class WorkoutSessionJpaEntity {

    @Id
    private UUID id;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(length = 1000)
    private String notes;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<SessionExerciseJpaEntity> exercises = new ArrayList<>();

    /** Required by JPA. */
    protected WorkoutSessionJpaEntity() {
    }

    WorkoutSessionJpaEntity(UUID id, UUID clientId, Instant startedAt, Instant completedAt, String notes) {
        this.id = id;
        this.clientId = clientId;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.notes = notes;
    }

    void addExercise(SessionExerciseJpaEntity exercise) {
        exercises.add(exercise);
    }

    UUID getId() {
        return id;
    }

    UUID getClientId() {
        return clientId;
    }

    Instant getStartedAt() {
        return startedAt;
    }

    Instant getCompletedAt() {
        return completedAt;
    }

    String getNotes() {
        return notes;
    }

    List<SessionExerciseJpaEntity> getExercises() {
        return exercises;
    }
}
