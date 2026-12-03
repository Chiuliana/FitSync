package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Entity;
import java.util.Objects;

/**
 * One exercise of a training day, with what the coach prescribes for it (FR-16). An entity, not a value: in a
 * client's copy of a plan (FR-17), this exercise of this day can be changed on its own.
 */
public final class PlanExercise extends Entity<PlanExerciseId> {

    private final ExerciseId exerciseId;
    private Prescription prescription;

    PlanExercise(PlanExerciseId id, ExerciseId exerciseId, Prescription prescription) {
        super(id);
        this.exerciseId = Objects.requireNonNull(exerciseId, "exerciseId must not be null");
        this.prescription = Objects.requireNonNull(prescription, "prescription must not be null");
    }

    /** The same exercise and prescription, as a new part with its own id (Prototype, pattern 2). */
    PlanExercise copy() {
        return new PlanExercise(PlanExerciseId.newId(), exerciseId, prescription);
    }

    /** Personalises this exercise: another number of sets or another rep range (FR-17). */
    void prescribe(Prescription newPrescription) {
        this.prescription = Objects.requireNonNull(newPrescription, "prescription must not be null");
    }

    public ExerciseId exerciseId() {
        return exerciseId;
    }

    public Prescription prescription() {
        return prescription;
    }
}
