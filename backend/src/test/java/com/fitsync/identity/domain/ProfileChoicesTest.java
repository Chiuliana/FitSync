package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import org.junit.jupiter.api.Test;

/** Sex, activity level and goal all accept their names in any letter case and refuse anything else. */
class ProfileChoicesTest {

    @Test
    void acceptsTheNamesInAnyLetterCase() {
        assertThat(Sex.parse("female")).isEqualTo(Result.success(Sex.FEMALE));
        assertThat(ActivityLevel.parse(" Very_Active ")).isEqualTo(Result.success(ActivityLevel.VERY_ACTIVE));
        assertThat(Goal.parse("cut")).isEqualTo(Result.success(Goal.CUT));
    }

    @Test
    void refusesUnknownOrMissingValuesWithTheirOwnCode() {
        assertThat(Sex.parse("other")).isEqualTo(Result.failure(IdentityErrors.SEX_UNKNOWN));
        assertThat(ActivityLevel.parse("lazy")).isEqualTo(Result.failure(IdentityErrors.ACTIVITY_LEVEL_UNKNOWN));
        assertThat(Goal.parse(null)).isEqualTo(Result.failure(IdentityErrors.GOAL_UNKNOWN));
    }
}
