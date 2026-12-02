package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * The user's birth date. The age is calculated from it on demand ({@link #ageOn}), because a stored age
 * would be wrong a year later. Only ages between {@value #MIN_AGE} and {@value #MAX_AGE} are accepted:
 * the calorie formulas are meant for teenagers and adults.
 */
public record BirthDate(LocalDate value) implements ValueObject {

    public static final int MIN_AGE = 13;
    public static final int MAX_AGE = 100;

    public BirthDate {
        Objects.requireNonNull(value, "value must not be null");
    }

    /** Parses an ISO date (YYYY-MM-DD) and checks the age on {@code today}. */
    public static Result<BirthDate> parse(String raw, LocalDate today) {
        if (raw == null) {
            return Result.failure(IdentityErrors.BIRTH_DATE_INVALID);
        }
        LocalDate date;
        try {
            date = LocalDate.parse(raw.trim());
        } catch (DateTimeParseException malformed) {
            return Result.failure(IdentityErrors.BIRTH_DATE_INVALID);
        }
        var birthDate = new BirthDate(date);
        int age = birthDate.ageOn(today);
        if (date.isAfter(today) || age < MIN_AGE || age > MAX_AGE) {
            return Result.failure(IdentityErrors.AGE_OUT_OF_RANGE);
        }
        return Result.success(birthDate);
    }

    /** Age in completed years: someone born on 2000-06-15 is 25 on 2026-06-14 and 26 on 2026-06-15. */
    public int ageOn(LocalDate today) {
        return Period.between(value, today).getYears();
    }
}
