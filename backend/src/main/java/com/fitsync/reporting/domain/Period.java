package com.fitsync.reporting.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** The days from {@code from} to {@code to}, both included. */
public record Period(LocalDate from, LocalDate to) implements ValueObject {

    public Period {
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from must not be after to");
        }
    }

    public static Period day(LocalDate date) {
        return new Period(date, date);
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    public List<LocalDate> days() {
        return from.datesUntil(to.plusDays(1)).toList();
    }

    @Override
    public String toString() {
        return from + " to " + to;
    }
}
