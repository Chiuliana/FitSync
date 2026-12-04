package com.fitsync.identity.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Port: where refresh tokens are kept, by the hash of their secret. JPA in production, a fake in tests. */
public interface RefreshTokenRepository {

    Optional<RefreshToken> findByHash(String tokenHash);

    void save(RefreshToken token);

    /** Revokes every token of a family that is not revoked yet: sign-out, or a reused token. */
    void revokeFamily(UUID familyId, Instant now);
}
