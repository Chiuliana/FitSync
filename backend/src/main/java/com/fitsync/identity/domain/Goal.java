package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.Result;

/**
 * What the user wants to achieve (FR-03). Later the goal chooses a consistent family of settings:
 * the calorie target in Nutrition and the default progression strategy in Training (Abstract Factory).
 */
public enum Goal {
    CUT,
    BULK,
    MAINTAIN;

    public static Result<Goal> parse(String raw) {
        return Choices.parse(Goal.class, raw, IdentityErrors.GOAL_UNKNOWN);
    }
}
