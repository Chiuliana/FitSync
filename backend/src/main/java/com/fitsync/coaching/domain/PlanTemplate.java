package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A coach's plan template (FR-16; specification, section 9: PlanTemplate → PlanWeek → PlanDay → PlanExercise): weeks
 * of training days, each with exercises and their target sets and reps. The coach builds it once and later assigns
 * a copy to each client (FR-17).
 * <p>
 * Built only through {@link PlanTemplateBuilder} (Builder, pattern 1), which checks the whole tree before handing
 * it out, so a template without weeks, or a day without exercises, can never exist.
 */
public final class PlanTemplate extends AggregateRoot<PlanTemplateId> {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_WEEKS = 12;

    private final CoachId ownerId;
    private final String name;
    private final Instant createdAt;
    private final List<PlanWeek> weeks = new ArrayList<>();

    PlanTemplate(PlanTemplateId id, CoachId ownerId, String name, Instant createdAt, List<PlanWeek> weeks) {
        super(id);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.weeks.addAll(weeks);
    }

    /** Starts building a template (Builder, pattern 1). */
    public static PlanTemplateBuilder builder(CoachId owner, String name, Instant createdAt) {
        return new PlanTemplateBuilder(owner, name, createdAt);
    }

    public boolean isOwnedBy(CoachId coach) {
        return ownerId.equals(coach);
    }

    public CoachId ownerId() {
        return ownerId;
    }

    public String name() {
        return name;
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** Week 1 first. */
    public List<PlanWeek> weeks() {
        return Collections.unmodifiableList(weeks);
    }

    /** Every exercise the template uses, once each, in the order they first appear. */
    public Set<ExerciseId> exerciseIds() {
        Set<ExerciseId> ids = new LinkedHashSet<>();
        weeks.forEach(week -> week.days().forEach(day -> day.exercises()
                .forEach(exercise -> ids.add(exercise.exerciseId()))));
        return Collections.unmodifiableSet(ids);
    }
}
