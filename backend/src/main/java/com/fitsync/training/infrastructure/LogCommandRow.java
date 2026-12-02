package com.fitsync.training.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * One row of {@code training.log_command}: a saved {@code LogCommand} of the undo/redo history (FR-07).
 * <p>
 * It is an {@code @Embeddable}, not an entity: a row has no identity of its own and only makes sense as part of its
 * session's list. {@link WorkoutSessionMapper} converts it to and from the domain's commands; which columns are
 * filled depends on the {@link Kind} (see the migration {@code training/V4}).
 */
@Embeddable
class LogCommandRow {

    enum Stack { DONE, UNDONE }

    enum Kind { ADD_SET, EDIT_SET, REMOVE_SET }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 6)
    private Stack stack;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Kind kind;

    @Column(name = "session_exercise_id", nullable = false)
    private UUID sessionExerciseId;

    @Column(name = "set_id", nullable = false)
    private UUID setId;

    @Column(nullable = false)
    private short reps;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(precision = 3, scale = 1)
    private BigDecimal rpe;

    @Column(nullable = false)
    private boolean warmup;

    @Column(name = "before_reps")
    private Short beforeReps;

    @Column(name = "before_weight_kg", precision = 6, scale = 2)
    private BigDecimal beforeWeightKg;

    @Column(name = "before_rpe", precision = 3, scale = 1)
    private BigDecimal beforeRpe;

    @Column(name = "before_warmup")
    private Boolean beforeWarmup;

    @Column(name = "set_position")
    private Short setPosition;

    /** Required by JPA. */
    protected LogCommandRow() {
    }

    LogCommandRow(Stack stack, Kind kind, UUID sessionExerciseId, SetColumns set, SetColumns before,
                  Short setPosition) {
        this.stack = stack;
        this.kind = kind;
        this.sessionExerciseId = sessionExerciseId;
        this.setId = set.id();
        this.reps = set.reps();
        this.weightKg = set.weightKg();
        this.rpe = set.rpe();
        this.warmup = set.warmup();
        if (before != null) {
            this.beforeReps = before.reps();
            this.beforeWeightKg = before.weightKg();
            this.beforeRpe = before.rpe();
            this.beforeWarmup = before.warmup();
        }
        this.setPosition = setPosition;
    }

    /** The values of one set, as they are stored in a row. */
    record SetColumns(UUID id, short reps, BigDecimal weightKg, BigDecimal rpe, boolean warmup) {
    }

    Stack getStack() {
        return stack;
    }

    Kind getKind() {
        return kind;
    }

    UUID getSessionExerciseId() {
        return sessionExerciseId;
    }

    /** The added or removed set, or the new version of an edited set. */
    SetColumns getSet() {
        return new SetColumns(setId, reps, weightKg, rpe, warmup);
    }

    /** The old version of an edited set; it has the same id. Only for {@link Kind#EDIT_SET}. */
    SetColumns getBefore() {
        return new SetColumns(setId, beforeReps, beforeWeightKg, beforeRpe, beforeWarmup);
    }

    /** Only for {@link Kind#REMOVE_SET}. */
    short getSetPosition() {
        return setPosition;
    }
}
