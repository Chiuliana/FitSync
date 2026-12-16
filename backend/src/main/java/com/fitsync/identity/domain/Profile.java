package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A user's body data and goal (FR-03), used later by Nutrition (calorie target) and Training
 * (default progression strategy). One profile per user, identified by the user's id.
 * <p>
 * Every part is already a valid value object, so building a profile cannot fail; the checks happen
 * when the values are parsed. Filling in the profile again replaces it as a whole.
 */
public final class Profile extends AggregateRoot<UserId> {

    private final BirthDate birthDate;
    private final Sex sex;
    private final Height height;
    private final ActivityLevel activityLevel;
    private final Goal goal;

    private Profile(UserId userId, BirthDate birthDate, Sex sex, Height height, ActivityLevel activityLevel, Goal goal) {
        super(userId);
        this.birthDate = Objects.requireNonNull(birthDate, "birthDate must not be null");
        this.sex = Objects.requireNonNull(sex, "sex must not be null");
        this.height = Objects.requireNonNull(height, "height must not be null");
        this.activityLevel = Objects.requireNonNull(activityLevel, "activityLevel must not be null");
        this.goal = Objects.requireNonNull(goal, "goal must not be null");
    }

    public static Profile of(UserId userId, BirthDate birthDate, Sex sex, Height height,
                             ActivityLevel activityLevel, Goal goal) {
        return new Profile(userId, birthDate, sex, height, activityLevel, goal);
    }

    /**
     * The profile that replaces this one when the user fills it in again. Records {@link GoalChanged} when the goal is
     * another one, because other modules keep results worked out from it.
     */
    public Profile replaceWith(BirthDate birthDate, Sex sex, Height height, ActivityLevel activityLevel, Goal goal,
                               Instant now) {
        var replacement = new Profile(id(), birthDate, sex, height, activityLevel, goal);
        if (goal != this.goal) {
            replacement.registerEvent(new GoalChanged(id(), goal, now));
        }
        return replacement;
    }

    public UserId userId() {
        return id();
    }

    public int ageOn(LocalDate today) {
        return birthDate.ageOn(today);
    }

    public BirthDate birthDate() {
        return birthDate;
    }

    public Sex sex() {
        return sex;
    }

    public Height height() {
        return height;
    }

    public ActivityLevel activityLevel() {
        return activityLevel;
    }

    public Goal goal() {
        return goal;
    }
}
