package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import org.junit.jupiter.api.Test;

class PasswordTest {

    @Test
    void acceptsAPasswordOfAtLeastEightCharacters() {
        assertThat(Password.parse("gym-2026").isSuccess()).isTrue();
    }

    @Test
    void rejectsAPasswordShorterThanEightCharacters() {
        assertThat(Password.parse("short")).isEqualTo(Result.failure(IdentityErrors.PASSWORD_TOO_SHORT));
        assertThat(Password.parse(null)).isEqualTo(Result.failure(IdentityErrors.PASSWORD_TOO_SHORT));
    }

    @Test
    void rejectsAPasswordLongerThanWhatBcryptCanUse() {
        assertThat(Password.parse("a".repeat(72)).isSuccess()).isTrue();
        assertThat(Password.parse("a".repeat(73))).isEqualTo(Result.failure(IdentityErrors.PASSWORD_TOO_LONG));
    }

    @Test
    void theLimitCountsBytesNotCharacters() {
        // "ă" takes 2 bytes in UTF-8: 37 of them are 74 bytes, over BCrypt's 72-byte limit.
        assertThat(Password.parse("ă".repeat(37))).isEqualTo(Result.failure(IdentityErrors.PASSWORD_TOO_LONG));
    }

    @Test
    void neverRevealsItselfInLogs() {
        assertThat(new Password("my-secret-1").toString()).doesNotContain("my-secret-1");
        assertThat(new PasswordHash("$2a$10$abc").toString()).doesNotContain("$2a$10$abc");
    }
}
