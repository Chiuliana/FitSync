package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A refresh token (FR-01, NFR-01): it lets a signed-in user get a new 15-minute access token without typing the
 * password again.
 * <p>
 * The rules:
 * <ul>
 *   <li><b>One use only (rotation).</b> Every refresh {@link #rotate rotates} the token: this one is marked used
 *       and a new one is issued. The tokens a sign-in leads to form one <b>family</b>.</li>
 *   <li><b>Reuse means theft.</b> A used token should never come back. If it does, somebody copied it, and nobody
 *       can tell whether the thief or the user is the one asking. The whole family is revoked, so both must sign
 *       in again with the password.</li>
 *   <li><b>It expires</b> (7 days by default) and is revoked when the user signs out.</li>
 * </ul>
 * Only the {@link RefreshTokenSecret#hash hash} of the secret is kept; the secret itself goes to the client once.
 */
public final class RefreshToken extends AggregateRoot<RefreshTokenId> {

    /** A new token and the secret to give the client: the only moment the secret exists in the backend. */
    public record Issued(RefreshToken token, String secret) {

        @Override
        public String toString() {
            return "Issued[token=" + token.id().value() + ", secret=******]";
        }
    }

    private final UserId userId;
    private final UUID familyId;
    private final String tokenHash;
    private final Instant issuedAt;
    private final Instant expiresAt;
    private Instant usedAt;
    private Instant revokedAt;

    private RefreshToken(RefreshTokenId id, UserId userId, UUID familyId, String tokenHash, Instant issuedAt,
                         Instant expiresAt, Instant usedAt, Instant revokedAt) {
        super(id);
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.familyId = Objects.requireNonNull(familyId, "familyId must not be null");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash must not be null");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        this.usedAt = usedAt;
        this.revokedAt = revokedAt;
    }

    /** The first token of a new family, at sign-in. */
    public static Issued issue(UserId userId, Instant now, Duration lifetime) {
        return issueInFamily(userId, UUID.randomUUID(), now, lifetime);
    }

    public static RefreshToken reconstitute(RefreshTokenId id, UserId userId, UUID familyId, String tokenHash,
                                            Instant issuedAt, Instant expiresAt, Instant usedAt, Instant revokedAt) {
        return new RefreshToken(id, userId, familyId, tokenHash, issuedAt, expiresAt, usedAt, revokedAt);
    }

    private static Issued issueInFamily(UserId userId, UUID familyId, Instant now, Duration lifetime) {
        String secret = RefreshTokenSecret.generate();
        var token = new RefreshToken(RefreshTokenId.newId(), userId, familyId, RefreshTokenSecret.hash(secret), now,
                now.plus(lifetime), null, null);
        return new Issued(token, secret);
    }

    /** Can still be exchanged: never used, not revoked, not expired. */
    public boolean isUsable(Instant now) {
        return usedAt == null && revokedAt == null && now.isBefore(expiresAt);
    }

    /** Was already exchanged once: coming back again means somebody copied it. */
    public boolean wasUsed() {
        return usedAt != null;
    }

    /**
     * Exchanges this token for the next one in its family. Refused (empty) when the token is not
     * {@link #isUsable usable}; the caller decides what a reuse means.
     */
    public Optional<Issued> rotate(Instant now, Duration lifetime) {
        if (!isUsable(now)) {
            return Optional.empty();
        }
        usedAt = now;
        return Optional.of(issueInFamily(userId, familyId, now, lifetime));
    }

    public UserId userId() {
        return userId;
    }

    public UUID familyId() {
        return familyId;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public Instant issuedAt() {
        return issuedAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Optional<Instant> usedAt() {
        return Optional.ofNullable(usedAt);
    }

    public Optional<Instant> revokedAt() {
        return Optional.ofNullable(revokedAt);
    }
}
