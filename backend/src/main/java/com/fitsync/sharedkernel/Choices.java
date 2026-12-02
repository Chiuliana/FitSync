package com.fitsync.sharedkernel;

import java.util.Locale;

/**
 * Parses user input into one of a fixed set of choices (an enum), ignoring letter case and surrounding spaces:
 * {@code Choices.parse(Goal.class, " cut ", GOAL_UNKNOWN)} gives {@code Goal.CUT}.
 */
public final class Choices {

    public static <E extends Enum<E>> Result<E> parse(Class<E> choices, String raw, DomainError ifUnknown) {
        if (raw == null) {
            return Result.failure(ifUnknown);
        }
        try {
            return Result.success(Enum.valueOf(choices, raw.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Result.failure(ifUnknown);
        }
    }

    private Choices() {
    }
}
