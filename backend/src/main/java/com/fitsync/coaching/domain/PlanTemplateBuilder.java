package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <b>Builder pattern</b>, second use (pattern 1; specification, section 8: "Training, Coaching"): assembles a
 * {@link PlanTemplate} step by step (FR-16).
 * <p>
 * <b>The problem.</b> A template is a tree four levels deep: template → weeks → days → exercises with their sets and
 * reps. Building it with constructors means creating the leaves first and passing lists of lists upwards, so the
 * code reads inside out, and nothing checks the whole tree in one place. The same tree is built from a coach's
 * request, from the database, and in the tests.
 * <p>
 * <b>The solution.</b> Each method adds one part and returns the builder, so the calls read like the plan:
 * <pre>{@code
 * PlanTemplate.builder(coach, "Beginner full body", now)
 *         .week()
 *             .day("Full body A")
 *                 .exercise(squat, Prescription.of(3, 5))
 *                 .exercise(bench, Prescription.of(3, 8, 12))
 *             .day("Full body B")
 *                 .exercise(deadlift, Prescription.of(1, 5))
 *         .week()
 *             ...
 *         .build();
 * }</pre>
 * A day goes to the week added just before it, an exercise to the day added just before it. Adding them in the
 * wrong order is a programming error ({@link IllegalStateException}).
 * <p>
 * <b>Unlike the week 3 builder</b>, {@link #build()} returns a {@link Result}: a workout is built by code, but a
 * template comes from what a coach typed, so a template with no weeks, an empty day or a nameless template is an
 * answer to show the coach, not a crash. A builder builds one template only.
 */
public final class PlanTemplateBuilder {

    private final CoachId owner;
    private final String name;
    private final Instant createdAt;
    private PlanTemplateId id = PlanTemplateId.newId();
    private PlanTemplateId copiedFrom;
    private final List<PlanWeek> weeks = new ArrayList<>();
    private boolean built;

    /** Use {@link PlanTemplate#builder}. */
    PlanTemplateBuilder(CoachId owner, String name, Instant createdAt) {
        this.owner = Objects.requireNonNull(owner, "owner must not be null");
        this.name = name;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    /** The id of an existing template; when not given, the template gets a new id. */
    public PlanTemplateBuilder id(PlanTemplateId id) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        return this;
    }

    /** The template a stored copy was made from (used when loading a client's copy). */
    public PlanTemplateBuilder copiedFrom(PlanTemplateId template) {
        this.copiedFrom = Objects.requireNonNull(template, "template must not be null");
        return this;
    }

    /** Adds a new week; the days that follow belong to it. */
    public PlanTemplateBuilder week() {
        return week(PlanWeekId.newId());
    }

    /** Adds an existing week, keeping its id (used when loading a template). */
    public PlanTemplateBuilder week(PlanWeekId id) {
        weeks.add(new PlanWeek(id));
        return this;
    }

    /** Adds a new training day to the week added last; the exercises that follow belong to it. */
    public PlanTemplateBuilder day(String name) {
        return day(PlanDayId.newId(), name);
    }

    /** Adds an existing training day, keeping its id. */
    public PlanTemplateBuilder day(PlanDayId id, String name) {
        if (weeks.isEmpty()) {
            throw new IllegalStateException("Add a week before adding its days");
        }
        weeks.getLast().add(new PlanDay(id, name == null ? "" : name.strip()));
        return this;
    }

    /** Adds a new exercise to the day added last. */
    public PlanTemplateBuilder exercise(ExerciseId exerciseId, Prescription prescription) {
        return exercise(PlanExerciseId.newId(), exerciseId, prescription);
    }

    /** Adds an existing exercise, keeping its id. */
    public PlanTemplateBuilder exercise(PlanExerciseId id, ExerciseId exerciseId, Prescription prescription) {
        if (weeks.isEmpty() || weeks.getLast().days().isEmpty()) {
            throw new IllegalStateException("Add a day before adding its exercises");
        }
        weeks.getLast().days().getLast().add(new PlanExercise(id, exerciseId, prescription));
        return this;
    }

    /**
     * Checks the whole tree and creates the template, or says what is wrong (the first problem, from the top of the
     * tree down). Can be called only once.
     */
    public Result<PlanTemplate> build() {
        if (built) {
            throw new IllegalStateException("This builder has already built its template");
        }
        built = true;
        var trimmed = name == null ? "" : name.strip();
        if (trimmed.isEmpty() || trimmed.length() > PlanTemplate.MAX_NAME_LENGTH) {
            return Result.failure(CoachingErrors.TEMPLATE_NAME_INVALID);
        }
        if (weeks.isEmpty() || weeks.size() > PlanTemplate.MAX_WEEKS) {
            return Result.failure(CoachingErrors.WEEKS_INVALID);
        }
        for (var week : weeks) {
            if (week.days().isEmpty() || week.days().size() > PlanWeek.MAX_DAYS || week.days().stream()
                    .anyMatch(day -> day.name().isEmpty() || day.name().length() > PlanDay.MAX_NAME_LENGTH)) {
                return Result.failure(CoachingErrors.DAYS_INVALID);
            }
        }
        for (var week : weeks) {
            if (week.days().stream().anyMatch(day -> day.exercises().isEmpty()
                    || day.exercises().size() > PlanDay.MAX_EXERCISES)) {
                return Result.failure(CoachingErrors.EXERCISES_INVALID);
            }
        }
        return Result.success(new PlanTemplate(id, owner, trimmed, createdAt, copiedFrom, weeks));
    }
}
