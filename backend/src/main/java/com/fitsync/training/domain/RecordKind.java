package com.fitsync.training.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The kinds of personal record (FR-08). Each kind knows how to measure itself from the working sets of one exercise
 * in one workout, so the detector treats them all alike and a new kind is one more constant.
 */
public enum RecordKind {

    /** The heaviest weight lifted in a working set. */
    MAX_WEIGHT {
        @Override
        public Optional<RecordValue> measure(List<SetEntry> workingSets) {
            return workingSets.stream().map(SetEntry::weight).max(Comparator.naturalOrder()).map(RecordValue::of);
        }
    },

    /**
     * The estimated one-rep maximum (Epley: weight × (1 + reps / 30)), from the best working set of at most
     * {@value #MAX_REPS_FOR_ESTIMATE} reps; one rep is the weight itself. Past 12 reps the formula is not reliable,
     * so those sets are left out.
     */
    ESTIMATED_1RM {
        @Override
        public Optional<RecordValue> measure(List<SetEntry> workingSets) {
            return workingSets.stream()
                    .filter(set -> set.reps().value() <= MAX_REPS_FOR_ESTIMATE && set.weight().kg().signum() > 0)
                    .map(set -> estimateOneRepMax(set.weight(), set.reps().value()))
                    .max(Comparator.naturalOrder());
        }
    },

    /** The volume of the exercise in one workout: weight × reps over its working sets. */
    VOLUME {
        @Override
        public Optional<RecordValue> measure(List<SetEntry> workingSets) {
            var total = workingSets.stream()
                    .map(set -> set.weight().kg().multiply(BigDecimal.valueOf(set.reps().value())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return total.signum() > 0 ? Optional.of(new RecordValue(total.min(RecordValue.MAX_KG))) : Optional.empty();
        }
    };

    public static final int MAX_REPS_FOR_ESTIMATE = 12;

    /** The record this kind would be for these working sets; empty when there is nothing to measure. */
    public abstract Optional<RecordValue> measure(List<SetEntry> workingSets);

    static RecordValue estimateOneRepMax(Weight weight, int reps) {
        if (reps == 1) {
            return RecordValue.of(weight);
        }
        var factor = BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 6, RoundingMode.HALF_UP));
        return new RecordValue(weight.kg().multiply(factor).setScale(1, RoundingMode.HALF_UP));
    }
}
