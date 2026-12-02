package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.Result;

/** Biological sex, as used by the calorie formulas (Mifflin–St Jeor and the others have a version for each). */
public enum Sex {
    MALE,
    FEMALE;

    public static Result<Sex> parse(String raw) {
        return Choices.parse(Sex.class, raw, IdentityErrors.SEX_UNKNOWN);
    }
}
