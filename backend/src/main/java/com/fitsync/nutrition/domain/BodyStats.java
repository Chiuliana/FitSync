package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * What the energy formulas need to know about a client's body (FR-12): everything a {@link BmrFormula} may use. The
 * ranges are the profile's (age 13–100, height 100–250 cm) and the weigh-in's (20–400 kg).
 *
 * @param bodyFatPercent optional: only {@link KatchMcArdle} needs it
 */
public record BodyStats(Sex sex, int ageYears, int heightCm, BigDecimal weightKg, Optional<BigDecimal> bodyFatPercent)
        implements ValueObject {

    public static final int MIN_AGE = 13;
    public static final int MAX_AGE = 100;
    public static final int MIN_HEIGHT_CM = 100;
    public static final int MAX_HEIGHT_CM = 250;
    public static final BigDecimal MIN_WEIGHT_KG = BigDecimal.valueOf(20);
    public static final BigDecimal MAX_WEIGHT_KG = BigDecimal.valueOf(400);
    /** Below about 3 % a body cannot work; above 70 % is not a real measurement. */
    public static final BigDecimal MIN_BODY_FAT = BigDecimal.valueOf(3);
    public static final BigDecimal MAX_BODY_FAT = BigDecimal.valueOf(70);

    public BodyStats {
        Objects.requireNonNull(sex, "sex must not be null");
        Objects.requireNonNull(weightKg, "weightKg must not be null");
        Objects.requireNonNull(bodyFatPercent, "bodyFatPercent must not be null; use Optional.empty()");
        if (ageYears < MIN_AGE || ageYears > MAX_AGE) {
            throw new IllegalArgumentException("Age must be " + MIN_AGE + " to " + MAX_AGE + ": " + ageYears);
        }
        if (heightCm < MIN_HEIGHT_CM || heightCm > MAX_HEIGHT_CM) {
            throw new IllegalArgumentException("Height must be " + MIN_HEIGHT_CM + " to " + MAX_HEIGHT_CM + " cm");
        }
        if (weightKg.compareTo(MIN_WEIGHT_KG) < 0 || weightKg.compareTo(MAX_WEIGHT_KG) > 0) {
            throw new IllegalArgumentException("Weight must be " + MIN_WEIGHT_KG + " to " + MAX_WEIGHT_KG + " kg");
        }
        bodyFatPercent.ifPresent(percent -> {
            if (percent.compareTo(MIN_BODY_FAT) < 0 || percent.compareTo(MAX_BODY_FAT) > 0) {
                throw new IllegalArgumentException("Body fat must be " + MIN_BODY_FAT + " to " + MAX_BODY_FAT + " %");
            }
        });
    }

    /**
     * A body-fat percentage typed by a client: none is fine (only Katch-McArdle needs one), otherwise
     * 3 to 70 % with at most one decimal, as scales show it.
     */
    public static Result<Optional<BigDecimal>> parseBodyFat(BigDecimal raw) {
        if (raw == null) {
            return Result.success(Optional.empty());
        }
        if (raw.compareTo(MIN_BODY_FAT) < 0 || raw.compareTo(MAX_BODY_FAT) > 0 || raw.stripTrailingZeros().scale() > 1) {
            return Result.failure(NutritionErrors.BODY_FAT_INVALID);
        }
        return Result.success(Optional.of(raw));
    }

    /** Without a body-fat measurement: enough for every formula except Katch-McArdle. */
    public static BodyStats of(Sex sex, int ageYears, int heightCm, String weightKg) {
        return new BodyStats(sex, ageYears, heightCm, new BigDecimal(weightKg), Optional.empty());
    }

    /** The same body with a body-fat measurement. */
    public BodyStats withBodyFat(String percent) {
        return new BodyStats(sex, ageYears, heightCm, weightKg, Optional.of(new BigDecimal(percent)));
    }
}
