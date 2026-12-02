package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;

/** Height in whole centimetres, within a human range (also catches typos such as 1750 instead of 175). */
public record Height(int cm) implements ValueObject {

    public static final int MIN_CM = 100;
    public static final int MAX_CM = 250;

    public Height {
        if (cm < MIN_CM || cm > MAX_CM) {
            throw new IllegalArgumentException("Height out of range: " + cm);
        }
    }

    public static Result<Height> parse(Integer raw) {
        if (raw == null || raw < MIN_CM || raw > MAX_CM) {
            return Result.failure(IdentityErrors.HEIGHT_OUT_OF_RANGE);
        }
        return Result.success(new Height(raw));
    }
}
