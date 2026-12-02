package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class BirthDateTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Test
    void theAgeCountsOnlyCompletedYears() {
        var birthDate = new BirthDate(LocalDate.of(2000, 6, 15));

        assertThat(birthDate.ageOn(LocalDate.of(2026, 6, 14))).isEqualTo(25);
        assertThat(birthDate.ageOn(LocalDate.of(2026, 6, 15))).isEqualTo(26);
    }

    @Test
    void acceptsAnIsoDateWithinTheAgeRange() {
        assertThat(BirthDate.parse(" 2000-06-15 ", TODAY))
                .isEqualTo(Result.success(new BirthDate(LocalDate.of(2000, 6, 15))));
    }

    @Test
    void acceptsTheExactAgeLimits() {
        assertThat(BirthDate.parse("2013-12-02", TODAY).isSuccess()).isTrue();   // 13 today
        assertThat(BirthDate.parse("1925-12-03", TODAY).isSuccess()).isTrue();   // 100, turns 101 tomorrow
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "15.06.2000", "2000-13-01", "2001-02-29", "yesterday"})
    void refusesSomethingThatIsNotADate(String raw) {
        assertThat(BirthDate.parse(raw, TODAY)).isEqualTo(Result.failure(IdentityErrors.BIRTH_DATE_INVALID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-01-01", "2013-12-03", "1925-12-02"}) // future, 12 years old, 101 today
    void refusesAnAgeOutsideTheRange(String raw) {
        assertThat(BirthDate.parse(raw, TODAY)).isEqualTo(Result.failure(IdentityErrors.AGE_OUT_OF_RANGE));
    }
}
