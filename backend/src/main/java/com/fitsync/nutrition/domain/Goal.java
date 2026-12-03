package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.Result;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The client's goal, as Nutrition uses it (FR-03, FR-12): it chooses the {@link GoalProfileFactory} that creates the
 * client's calorie adjustment and macro split. Nutrition's own copy of the profile's value, like {@link Sex}.
 */
public enum Goal {
    CUT(CutProfileFactory::new),
    BULK(BulkProfileFactory::new),
    MAINTAIN(MaintainProfileFactory::new);

    /** A client who has not chosen a goal is not cutting or bulking. */
    public static final Goal DEFAULT = MAINTAIN;

    private final Supplier<GoalProfileFactory> factory;

    Goal(Supplier<GoalProfileFactory> factory) {
        this.factory = factory;
    }

    /** The concrete factory for this goal; the only place a goal turns into a factory. */
    public GoalProfileFactory factory() {
        return factory.get();
    }

    /** A goal's name as it comes from the profile; an unknown name is an error, not a guess. */
    public static Result<Goal> parse(String raw) {
        if (raw == null) {
            return Result.failure(NutritionErrors.GOAL_UNKNOWN);
        }
        try {
            return Result.success(valueOf(raw.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Result.failure(NutritionErrors.GOAL_UNKNOWN);
        }
    }
}
