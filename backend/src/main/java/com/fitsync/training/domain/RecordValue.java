package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * The value of a personal record, in kilograms (FR-08): a weight (maximum weight, estimated 1RM) or a volume, the sum
 * of weight × reps (which easily passes the 1000 kg a single {@link Weight} may have). Two decimals at most.
 */
public record RecordValue(BigDecimal kg) implements ValueObject, Comparable<RecordValue> {

    public static final BigDecimal MAX_KG = new BigDecimal("1000000");

    public RecordValue {
        Objects.requireNonNull(kg, "kg must not be null");
        if (kg.signum() < 0 || kg.compareTo(MAX_KG) > 0) {
            throw new IllegalArgumentException("A record must be between 0 and " + MAX_KG + " kg");
        }
        kg = kg.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        if (kg.scale() < 0) {
            kg = kg.setScale(0);
        }
    }

    public static RecordValue of(String kg) {
        return new RecordValue(new BigDecimal(kg));
    }

    public static RecordValue of(Weight weight) {
        return new RecordValue(weight.kg());
    }

    @Override
    public int compareTo(RecordValue other) {
        return kg.compareTo(other.kg);
    }

    @Override
    public String toString() {
        return kg.toPlainString() + " kg";
    }
}
