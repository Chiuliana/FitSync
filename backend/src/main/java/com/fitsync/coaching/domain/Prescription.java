package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;

/**
 * What the coach prescribes for one exercise of a training day: the number of working sets and the rep range
 * (FR-16). A fixed number of reps is a range of one: 3 × 5 is {@code (3, 5, 5)}; 3 × 8–12 suits double progression.
 */
public record Prescription(int sets, int minReps, int maxReps) implements ValueObject {

    public static final int MAX_SETS = 10;
    public static final int MAX_REPS = 50;

    public Prescription {
        if (sets < 1 || sets > MAX_SETS || minReps < 1 || maxReps > MAX_REPS || minReps > maxReps) {
            throw new IllegalArgumentException(CoachingErrors.PRESCRIPTION_INVALID.message());
        }
    }

    /** Fixed reps, e.g. 3 × 5. */
    public static Prescription of(int sets, int reps) {
        return new Prescription(sets, reps, reps);
    }

    /** A rep range, e.g. 3 × 8–12. */
    public static Prescription of(int sets, int minReps, int maxReps) {
        return new Prescription(sets, minReps, maxReps);
    }

    /** From what a coach typed; {@code maxReps} left out means fixed reps. */
    public static Result<Prescription> parse(Integer sets, Integer minReps, Integer maxReps) {
        if (sets == null || minReps == null) {
            return Result.failure(CoachingErrors.PRESCRIPTION_INVALID);
        }
        try {
            return Result.success(new Prescription(sets, minReps, maxReps == null ? minReps : maxReps));
        } catch (IllegalArgumentException invalid) {
            return Result.failure(CoachingErrors.PRESCRIPTION_INVALID);
        }
    }
}
