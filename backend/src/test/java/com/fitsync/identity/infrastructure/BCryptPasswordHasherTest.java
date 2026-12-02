package com.fitsync.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.domain.Password;
import org.junit.jupiter.api.Test;

class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();
    private final Password password = new Password("gym-2026");

    @Test
    void theHashIsABcryptHashAndNotThePassword() {
        var hash = hasher.hash(password);

        assertThat(hash.value()).startsWith("$2").doesNotContain("gym-2026");
    }

    @Test
    void theSamePasswordGivesADifferentHashEachTimeBecauseOfTheSalt() {
        assertThat(hasher.hash(password)).isNotEqualTo(hasher.hash(password));
    }

    @Test
    void checksAPasswordAgainstAHash() {
        var hash = hasher.hash(password);

        assertThat(hasher.matches(password, hash)).isTrue();
        assertThat(hasher.matches(new Password("gym-2027"), hash)).isFalse();
    }
}
