package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** FR-20: each level widens the audience of the one before it. */
class VisibilityTest {

    @ParameterizedTest(name = "{0}: self {1}, coach {2}, friend {3}, stranger {4}")
    @CsvSource({
            "PRIVATE, true, false, false, false",
            "COACH,   true, true,  false, false",
            "FRIENDS, true, true,  true,  false",
            "PUBLIC,  true, true,  true,  true"})
    void whoMaySeeEachLevel(Visibility level, boolean self, boolean coach, boolean friend, boolean stranger) {
        assertThat(level.allows(Relationship.SELF)).isEqualTo(self);
        assertThat(level.allows(Relationship.COACH)).isEqualTo(coach);
        assertThat(level.allows(Relationship.FRIEND)).isEqualTo(friend);
        assertThat(level.allows(Relationship.STRANGER)).isEqualTo(stranger);
    }
}
