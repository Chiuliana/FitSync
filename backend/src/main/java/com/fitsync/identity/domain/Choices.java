package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.util.Locale;

/** Parses user input into one of a fixed set of choices (an enum), case-insensitively. */
final class Choices {

    static <E extends Enum<E>> Result<E> parse(Class<E> choices, String raw, DomainError ifUnknown) {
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
