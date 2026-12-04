package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import com.fitsync.sharedkernel.ValueObject;

/**
 * What the participants try to reach (FR-22): {@code workouts} completed workouts within {@code days} days, e.g.
 * 12 workouts in 30 days.
 */
public record ChallengeGoal(ChallengeType type, int workouts, int days) implements ValueObject {

    public static final int MAX_WORKOUTS = 100;
    public static final int MAX_DAYS = 365;

    public ChallengeGoal {
        if (type == null || workouts < 1 || workouts > MAX_WORKOUTS || days < 1 || days > MAX_DAYS) {
            throw new IllegalArgumentException("Invalid challenge goal: " + workouts + " workouts in " + days + " days");
        }
    }

    /** A "workouts in days" goal, refused when a number is out of range. */
    public static Result<ChallengeGoal> workoutsInDays(int workouts, int days) {
        if (workouts < 1 || workouts > MAX_WORKOUTS || days < 1 || days > MAX_DAYS) {
            return Result.failure(SocialErrors.CHALLENGE_GOAL_INVALID);
        }
        return Result.success(new ChallengeGoal(ChallengeType.WORKOUT_COUNT, workouts, days));
    }
}
