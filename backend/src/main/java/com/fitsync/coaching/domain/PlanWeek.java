package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Entity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** One week of a plan, with its training days in order (FR-16). Its number is its place in the template. */
public final class PlanWeek extends Entity<PlanWeekId> {

    public static final int MAX_DAYS = 7;

    private final List<PlanDay> days = new ArrayList<>();

    PlanWeek(PlanWeekId id) {
        super(id);
    }

    void add(PlanDay day) {
        days.add(Objects.requireNonNull(day, "day must not be null"));
    }

    public List<PlanDay> days() {
        return Collections.unmodifiableList(days);
    }
}
