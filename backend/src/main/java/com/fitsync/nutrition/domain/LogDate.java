package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;
import java.time.LocalDate;
import java.util.Objects;

/**
 * The day a meal or a glass of water counts toward, in the <b>client's</b> calendar (FR-10, FR-13).
 * <p>
 * The client sends it: at 00:30 on 4 December in Bucharest it is still 3 December in UTC, the server's clock, and
 * only the client's device knows its local day. So the server accepts up to one day after its own date. A day more
 * than {@value #MAX_DAYS_BACK} days ago is refused as a typing mistake.
 */
public record LogDate(LocalDate value) implements ValueObject {

    public static final int MAX_DAYS_BACK = 365;

    public LogDate {
        Objects.requireNonNull(value, "value must not be null");
    }

    /** {@code today} is the server's date; see the class comment for why one more day is allowed. */
    public static Result<LogDate> parse(LocalDate raw, LocalDate today) {
        if (raw == null || raw.isAfter(today.plusDays(1)) || raw.isBefore(today.minusDays(MAX_DAYS_BACK))) {
            return Result.failure(NutritionErrors.LOG_DATE_INVALID);
        }
        return Result.success(new LogDate(raw));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
