package com.fitsync.sharedkernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import org.junit.jupiter.api.Test;

class ChoicesTest {

    private static final DomainError UNKNOWN = new DomainError("day.unknown", "Unknown day");

    @Test
    void acceptsTheNameInAnyLetterCaseWithSurroundingSpaces() {
        assertThat(Choices.parse(DayOfWeek.class, " monday ", UNKNOWN)).isEqualTo(Result.success(DayOfWeek.MONDAY));
    }

    @Test
    void refusesAnUnknownOrMissingValueWithTheGivenError() {
        assertThat(Choices.parse(DayOfWeek.class, "someday", UNKNOWN)).isEqualTo(Result.failure(UNKNOWN));
        assertThat(Choices.parse(DayOfWeek.class, null, UNKNOWN)).isEqualTo(Result.failure(UNKNOWN));
    }
}
