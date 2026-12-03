package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.time.LocalDate;
import java.util.Objects;

/**
 * The day of a weigh-in, in the <b>client's</b> calendar (FR-14). As for meals and water, the client sends it: the
 * server runs in UTC, so up to one day after the server's date is accepted. A day more than
 * {@value #MAX_DAYS_BACK} days ago is refused as a typing mistake.
 * <p>
 * The same rule exists in Nutrition ({@code LogDate}); each module keeps its own copy, because modules share only
 * the shared kernel, and a calendar rule of two modules is not a building block every module needs.
 */
public record WeighInDate(LocalDate value) implements ValueObject, Comparable<WeighInDate> {

    public static final int MAX_DAYS_BACK = 365;

    public WeighInDate {
        Objects.requireNonNull(value, "value must not be null");
    }

    /** {@code today} is the server's date; see the class comment for why one more day is allowed. */
    public static Result<WeighInDate> parse(LocalDate raw, LocalDate today) {
        if (raw == null || raw.isAfter(today.plusDays(1)) || raw.isBefore(today.minusDays(MAX_DAYS_BACK))) {
            return Result.failure(MetricsErrors.DATE_INVALID);
        }
        return Result.success(new WeighInDate(raw));
    }

    @Override
    public int compareTo(WeighInDate other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
