package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.RefreshToken;
import com.fitsync.identity.domain.RefreshTokenId;
import com.fitsync.identity.domain.RefreshTokenRepository;
import com.fitsync.identity.domain.UserId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Adapter: implements the {@link RefreshTokenRepository} port with JPA and PostgreSQL. */
@Component
class JpaRefreshTokenRepository implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository jpa;

    JpaRefreshTokenRepository(RefreshTokenJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(JpaRefreshTokenRepository::toDomain);
    }

    @Override
    public void save(RefreshToken token) {
        jpa.save(new RefreshTokenJpaEntity(token.id().value(), token.userId().value(), token.familyId(),
                token.tokenHash(), token.issuedAt(), token.expiresAt(), token.usedAt().orElse(null),
                token.revokedAt().orElse(null)));
    }

    @Override
    public void revokeFamily(UUID familyId, Instant now) {
        jpa.revokeFamily(familyId, now);
    }

    private static RefreshToken toDomain(RefreshTokenJpaEntity row) {
        return RefreshToken.reconstitute(new RefreshTokenId(row.getId()), new UserId(row.getUserId()),
                row.getFamilyId(), row.getTokenHash(), row.getIssuedAt(), row.getExpiresAt(), row.getUsedAt(),
                row.getRevokedAt());
    }
}
