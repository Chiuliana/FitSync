package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The refresh token's own rules (FR-01, NFR-01): one use, one family, an end date, only a hash kept. */
class RefreshTokenTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final Duration WEEK = Duration.ofDays(7);
    private static final UserId ANA = new UserId(UUID.fromString("a0000000-0000-0000-0000-000000000001"));

    @Test
    void aNewTokenKeepsOnlyTheHashOfARandomSecret() {
        var issued = RefreshToken.issue(ANA, NOW, WEEK);

        assertThat(issued.secret()).hasSize(43).matches("[A-Za-z0-9_-]+");            // 256 bits, URL-safe
        assertThat(issued.token().tokenHash()).isEqualTo(RefreshTokenSecret.hash(issued.secret()))
                .hasSize(64).isNotEqualTo(issued.secret());
        assertThat(issued.token().expiresAt()).isEqualTo(NOW.plus(WEEK));
        assertThat(issued.token().isUsable(NOW)).isTrue();
        assertThat(RefreshToken.issue(ANA, NOW, WEEK).secret()).isNotEqualTo(issued.secret());
    }

    @Test
    void rotatingUsesTheTokenUpAndGivesTheNextOneOfTheSameFamily() {
        var first = RefreshToken.issue(ANA, NOW, WEEK).token();
        var later = NOW.plus(Duration.ofMinutes(20));

        var next = first.rotate(later, WEEK).orElseThrow();

        assertThat(first.wasUsed()).isTrue();
        assertThat(first.usedAt()).contains(later);
        assertThat(first.isUsable(later)).isFalse();
        assertThat(next.token().familyId()).isEqualTo(first.familyId());
        assertThat(next.token().userId()).isEqualTo(ANA);
        assertThat(next.token().expiresAt()).isEqualTo(later.plus(WEEK));            // the session slides on
        assertThat(first.rotate(later, WEEK)).isEmpty();                              // one use only
    }

    @Test
    void anExpiredOrRevokedTokenCannotBeRotated() {
        var token = RefreshToken.issue(ANA, NOW, WEEK).token();
        assertThat(token.rotate(NOW.plus(WEEK), WEEK)).isEmpty();
        assertThat(token.wasUsed()).isFalse();

        var revoked = RefreshToken.reconstitute(token.id(), ANA, token.familyId(), token.tokenHash(), NOW,
                NOW.plus(WEEK), null, NOW.plusSeconds(60));
        assertThat(revoked.rotate(NOW.plusSeconds(120), WEEK)).isEmpty();
    }

    @Test
    void aSignInStartsANewFamilyAndTheSecretIsHiddenInLogs() {
        var first = RefreshToken.issue(ANA, NOW, WEEK);
        var second = RefreshToken.issue(ANA, NOW, WEEK);

        assertThat(second.token().familyId()).isNotEqualTo(first.token().familyId());
        assertThat(first.toString()).doesNotContain(first.secret());
    }
}
