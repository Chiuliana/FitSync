package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Entity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** One training day of a plan week, e.g. "Push" or "Full body A", with its exercises in order (FR-16). */
public final class PlanDay extends Entity<PlanDayId> {

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MAX_EXERCISES = 15;

    private final String name;
    private final List<PlanExercise> exercises = new ArrayList<>();

    PlanDay(PlanDayId id, String name) {
        super(id);
        this.name = Objects.requireNonNull(name, "name must not be null");
    }

    void add(PlanExercise exercise) {
        exercises.add(Objects.requireNonNull(exercise, "exercise must not be null"));
    }

    /** The same day with a copy of each exercise, all with new ids (Prototype, pattern 2). */
    PlanDay copy() {
        var copy = new PlanDay(PlanDayId.newId(), name);
        exercises.forEach(exercise -> copy.add(exercise.copy()));
        return copy;
    }

    public String name() {
        return name;
    }

    /** In the order the client does them. */
    public List<PlanExercise> exercises() {
        return Collections.unmodifiableList(exercises);
    }
}
