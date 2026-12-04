package com.fitsync.identity.application;

import com.fitsync.identity.domain.RefreshToken;
import com.fitsync.identity.domain.RefreshTokenRepository;
import java.util.UUID;

import com.fitsync.identity.domain.AccessToken;
import com.fitsync.identity.domain.AccessTokenIssuer;
import com.fitsync.identity.domain.Email;
import com.fitsync.identity.domain.Password;
import com.fitsync.identity.domain.PasswordHash;
import com.fitsync.identity.domain.PasswordHasher;
import com.fitsync.identity.domain.Profile;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.UserRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Simple stand-ins for the Identity ports, so use cases are tested in plain Java:
 * no database, no BCrypt, no JWT, no Spring.
 */
final class IdentityFakes {

    static final class InMemoryUserRepository implements UserRepository {
        final Map<Email, User> users = new HashMap<>();

        @Override
        public Optional<User> findByEmail(Email email) {
            return Optional.ofNullable(users.get(email));
        }

        @Override
        public List<User> findAllById(Collection<UserId> ids) {
            return users.values().stream().filter(user -> ids.contains(user.id())).toList();
        }

        @Override
        public boolean existsByEmail(Email email) {
            return users.containsKey(email);
        }

        @Override
        public void save(User user) {
            users.put(user.email(), user);
        }

        @Override
        public List<User> findAll() {
            return List.copyOf(users.values());
        }
    }

    /** "Hashes" by adding a prefix, which makes assertions easy to read. */
    static final class FakePasswordHasher implements PasswordHasher {
        @Override
        public PasswordHash hash(Password password) {
            return new PasswordHash("hashed:" + password.value());
        }

        @Override
        public boolean matches(Password password, PasswordHash hash) {
            return hash.value().equals("hashed:" + password.value());
        }
    }

    static final class FakeTokenIssuer implements AccessTokenIssuer {
        static final Instant EXPIRES_AT = Instant.parse("2026-12-01T10:15:00Z");

        @Override
        public AccessToken issue(User user) {
            return new AccessToken("token-for-" + user.email().value(), EXPIRES_AT);
        }
    }

    /** Keeps tokens by the hash of their secret, like the real table. */
    static final class InMemoryRefreshTokenRepository implements RefreshTokenRepository {
        final Map<String, RefreshToken> tokens = new HashMap<>();

        @Override
        public Optional<RefreshToken> findByHash(String tokenHash) {
            return Optional.ofNullable(tokens.get(tokenHash));
        }

        @Override
        public void save(RefreshToken token) {
            tokens.put(token.tokenHash(), token);
        }

        @Override
        public void revokeFamily(UUID familyId, Instant now) {
            tokens.replaceAll((hash, token) -> token.familyId().equals(familyId) && token.revokedAt().isEmpty()
                    ? RefreshToken.reconstitute(token.id(), token.userId(), token.familyId(), token.tokenHash(),
                    token.issuedAt(), token.expiresAt(), token.usedAt().orElse(null), now)
                    : token);
        }
    }

    static final class InMemoryProfileRepository implements ProfileRepository {
        final Map<UserId, Profile> profiles = new HashMap<>();

        @Override
        public Optional<Profile> findByUserId(UserId userId) {
            return Optional.ofNullable(profiles.get(userId));
        }

        @Override
        public void save(Profile profile) {
            profiles.put(profile.userId(), profile);
        }
    }

    private IdentityFakes() {
    }
}
