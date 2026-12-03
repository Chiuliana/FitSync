package com.fitsync.coaching.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A coach's plan template (FR-16; specification, section 9: PlanTemplate → PlanWeek → PlanDay → PlanExercise): weeks
 * of training days, each with exercises and their target sets and reps. The coach builds it once and later assigns
 * a copy to each client (FR-17).
 * <p>
 * Built only through {@link PlanTemplateBuilder} (Builder, pattern 1), which checks the whole tree before handing
 * it out, so a template without weeks, or a day without exercises, can never exist.
 * <p>
 * <b>Prototype pattern</b> (pattern 2): a client gets a {@link #deepCopy()} of the template, which the coach can then
 * personalise ({@link #prescribe}). The copy is a template too (the specification's {@code TemplateCopyId}), marked
 * with {@link #copiedFrom()}.
 * <p>
 * <b>The problem.</b> The template is a tree of parts that can change (an exercise's prescription). A shallow copy
 * would share those parts: giving one client 4 sets of squats instead of 3 would change the coach's template and
 * every other client's plan. Building each client's plan again from the request would repeat the coach's work and
 * lose the link to the template.
 * <p>
 * <b>The solution.</b> Every level copies itself and its children ({@code PlanWeek.copy}, {@code PlanDay.copy},
 * {@code PlanExercise.copy}), each part with a new id. The copy shares only values that cannot change (names,
 * exercise ids, prescriptions), so the copies are independent.
 */
public final class PlanTemplate extends AggregateRoot<PlanTemplateId> implements Prototype<PlanTemplate> {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_WEEKS = 12;

    private final CoachId ownerId;
    private final String name;
    private final Instant createdAt;
    private final PlanTemplateId copiedFrom;
    private final List<PlanWeek> weeks = new ArrayList<>();

    PlanTemplate(PlanTemplateId id, CoachId ownerId, String name, Instant createdAt, PlanTemplateId copiedFrom,
                 List<PlanWeek> weeks) {
        super(id);
        this.copiedFrom = copiedFrom;
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.weeks.addAll(weeks);
    }

    /** Starts building a template (Builder, pattern 1). */
    public static PlanTemplateBuilder builder(CoachId owner, String name, Instant createdAt) {
        return new PlanTemplateBuilder(owner, name, createdAt);
    }

    /**
     * A copy of the whole tree with new ids at every level, for one client (Prototype, pattern 2). It keeps the
     * owner, name and creation time of the template, and remembers where it came from.
     */
    @Override
    public PlanTemplate deepCopy() {
        return new PlanTemplate(PlanTemplateId.newId(), ownerId, name, createdAt, id(),
                weeks.stream().map(PlanWeek::copy).toList());
    }

    /** Where in the tree an exercise is: week, day and exercise, each counted from 0. */
    public record Position(int week, int day, int exercise) {
    }

    /** The place of this exercise in the template; empty when the template has no such exercise. */
    public Optional<Position> positionOf(PlanExerciseId exerciseId) {
        for (int week = 0; week < weeks.size(); week++) {
            var days = weeks.get(week).days();
            for (int day = 0; day < days.size(); day++) {
                var exercises = days.get(day).exercises();
                for (int exercise = 0; exercise < exercises.size(); exercise++) {
                    if (exercises.get(exercise).id().equals(exerciseId)) {
                        return Optional.of(new Position(week, day, exercise));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Personalises the exercise at this place (FR-17). A copy has the same shape as its template, so the coach names
     * the exercise by its id in the template and the copy changes the exercise at the same place.
     */
    public Result<PlanTemplate> prescribe(Position position, Prescription prescription) {
        if (position.week() < 0 || position.week() >= weeks.size()) {
            return Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
        }
        var days = weeks.get(position.week()).days();
        if (position.day() < 0 || position.day() >= days.size()) {
            return Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
        }
        var exercises = days.get(position.day()).exercises();
        if (position.exercise() < 0 || position.exercise() >= exercises.size()) {
            return Result.failure(CoachingErrors.PLAN_EXERCISE_NOT_FOUND);
        }
        exercises.get(position.exercise()).prescribe(prescription);
        return Result.success(this);
    }

    /** The template this one was copied from; empty for a coach's own template. */
    public Optional<PlanTemplateId> copiedFrom() {
        return Optional.ofNullable(copiedFrom);
    }

    public boolean isCopy() {
        return copiedFrom != null;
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
