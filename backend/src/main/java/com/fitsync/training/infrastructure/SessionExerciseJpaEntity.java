package com.fitsync.training.infrastructure;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One row of {@code training.session_exercise}: an exercise of a session, with its sets. */
@Entity
@Table(name = "session_exercise", schema = "training")
class SessionExerciseJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private WorkoutSessionJpaEntity session;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(nullable = false)
    private short position;

    @OneToMany(mappedBy = "sessionExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<SetEntryJpaEntity> sets = new ArrayList<>();

    /** Required by JPA. */
    protected SessionExerciseJpaEntity() {
    }

    SessionExerciseJpaEntity(UUID id, WorkoutSessionJpaEntity session, UUID exerciseId, short position) {
        this.id = id;
        this.session = session;
        this.exerciseId = exerciseId;
        this.position = position;
    }

    void addSet(SetEntryJpaEntity set) {
        sets.add(set);
    }

    UUID getId() {
        return id;
    }

    UUID getExerciseId() {
        return exerciseId;
    }

    List<SetEntryJpaEntity> getSets() {
        return sets;
    }
}
