package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Entity;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * One logged set: how many repetitions, with which weight, and how hard it felt (FR-05).
 * <p>
 * The rule for RPE: a <b>working set</b> always has one, because the progression engine decides from it
 * (specification, section 7); a <b>warm-up set</b> never has one, because how a warm-up feels says nothing
 * about progress, and warm-ups are left out of the progression.
 * <p>
 * A set is immutable. Editing a set (FR-07) replaces it with a new {@code SetEntry} that keeps the same id.
 */
public final class SetEntry extends Entity<SetEntryId> {

    private final Reps reps;
    private final Weight weight;
    private final Rpe rpe;          // null for a warm-up set
    private final boolean warmup;

    private SetEntry(SetEntryId id, Reps reps, Weight weight, Rpe rpe, boolean warmup) {
        super(id);
        this.reps = Objects.requireNonNull(reps, "reps must not be null");
        this.weight = Objects.requireNonNull(weight, "weight must not be null");
        if (warmup && rpe != null) {
            throw new IllegalArgumentException("A warm-up set has no RPE");
        }
        if (!warmup && rpe == null) {
            throw new IllegalArgumentException("A working set needs an RPE");
        }
        this.rpe = rpe;
        this.warmup = warmup;
    }

    /** A new working set, with a new id. */
    public static SetEntry working(Reps reps, Weight weight, Rpe rpe) {
        return new SetEntry(SetEntryId.newId(), reps, weight, Objects.requireNonNull(rpe, "rpe must not be null"),
                false);
    }

    /** A new warm-up set, with a new id. */
    public static SetEntry warmup(Reps reps, Weight weight) {
        return new SetEntry(SetEntryId.newId(), reps, weight, null, true);
    }

    /**
     * A new set from the values a client typed. Each value is checked, then the RPE rule: a working set needs an RPE
     * and a warm-up set must not have one. The first problem is returned as an error.
     */
    public static Result<SetEntry> parse(Integer reps, BigDecimal weightKg, BigDecimal rpe, boolean warmup) {
        if (warmup && rpe != null) {
            return Result.failure(TrainingErrors.SET_WARMUP_HAS_RPE);
        }
        if (!warmup && rpe == null) {
            return Result.failure(TrainingErrors.SET_RPE_REQUIRED);
        }
        var parsedReps = Reps.parse(reps);
        var parsedWeight = Weight.parse(weightKg);
        var parsedRpe = warmup ? Result.<Rpe>success(null) : Rpe.parse(rpe);
        return Result.firstFailure(parsedReps, parsedWeight, parsedRpe)
                .<Result<SetEntry>>map(Result::failure)
                .orElseGet(() -> Result.success(new SetEntry(SetEntryId.newId(), parsedReps.orElseThrow(),
                        parsedWeight.orElseThrow(), parsedRpe.orElseThrow(), warmup)));
    }

    /** A set loaded from the database; {@code rpe} is {@code null} exactly when it is a warm-up set. */
    public static SetEntry reconstitute(SetEntryId id, Reps reps, Weight weight, Rpe rpe, boolean warmup) {
        return new SetEntry(id, reps, weight, rpe, warmup);
    }

    /**
     * The new version of this set when it is edited (FR-07): the values of {@code newValues}, with this set's id.
     * The id stays, so undo, redo and the client's screen still find the same set.
     */
    SetEntry editedTo(SetEntry newValues) {
        Objects.requireNonNull(newValues, "newValues must not be null");
        return new SetEntry(id(), newValues.reps, newValues.weight, newValues.rpe, newValues.warmup);
    }

    public Reps reps() {
        return reps;
    }

    public Weight weight() {
        return weight;
    }

    /** Empty for a warm-up set. */
    public Optional<Rpe> rpe() {
        return Optional.ofNullable(rpe);
    }

    public boolean isWarmup() {
        return warmup;
    }
}
