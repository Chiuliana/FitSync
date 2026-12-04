package com.fitsync.identity.infrastructure;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for access tokens, read from {@code fitsync.security.jwt.*} in application.yml.
 * The secret can be overridden with the environment variable {@code FITSYNC_SECURITY_JWT_SECRET}.
 *
 * @param secret         the key that signs and checks tokens (HMAC-SHA256); whoever knows it can forge tokens
 * @param issuer         written into every token and checked when a token comes back
 * @param accessTokenTtl how long a token is valid (NFR-01: 15 minutes)
 * @param refreshTokenTtl how long a refresh token can renew the session without the password (FR-01: 7 days)
 */
@ConfigurationProperties("fitsync.security.jwt")
record JwtProperties(
        String secret,
        @DefaultValue("fitsync") String issuer,
        @DefaultValue("15m") Duration accessTokenTtl,
        @DefaultValue("7d") Duration refreshTokenTtl) {

    /** HS256 needs a key of at least 256 bits. */
    static final int MIN_SECRET_BYTES = 32;
    /** Prefix of the development secret in application.yml; a warning is logged while it is in use. */
    static final String DEV_SECRET_PREFIX = "dev-only-";

    JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("fitsync.security.jwt.secret must be at least " + MIN_SECRET_BYTES
                    + " bytes (256 bits); set FITSYNC_SECURITY_JWT_SECRET, e.g. with `openssl rand -base64 48`");
        }
    }

    SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    boolean usesDevelopmentSecret() {
        return secret.startsWith(DEV_SECRET_PREFIX);
    }

    @Override
    public String toString() {
        return "JwtProperties[secret=******, issuer=" + issuer + ", accessTokenTtl=" + accessTokenTtl
                + ", refreshTokenTtl=" + refreshTokenTtl + "]";
    }
}
