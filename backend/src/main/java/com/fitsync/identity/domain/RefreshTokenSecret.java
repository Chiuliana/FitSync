package com.fitsync.identity.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * The secret part of a refresh token: 256 random bits, given to the client once and never stored (FR-01, NFR-01).
 * <p>
 * The database keeps only its SHA-256 {@link #hash}. If the table ever leaked, the hashes could not be turned
 * back into working tokens. A fast hash is enough here (unlike passwords, which need BCrypt): the secret is
 * random and 256 bits long, so there is nothing to guess.
 */
public final class RefreshTokenSecret {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int BYTES = 32;

    /** A new random secret, URL-safe text of 43 characters. */
    public static String generate() {
        byte[] bytes = new byte[BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** What the database stores and searches by: the SHA-256 of the secret, as 64 hex characters. */
    public static String hash(String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java runtime has SHA-256", e);
        }
    }

    private RefreshTokenSecret() {
    }
}
