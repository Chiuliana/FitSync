package com.fitsync.identity.application;

import java.time.Instant;

/**
 * Result of a sign-in or a refresh (FR-01): the short access token the client sends with every request, and the
 * refresh token it exchanges for the next pair when the access token runs out. Both are hidden in logs.
 */
public record LoggedIn(String accessToken, Instant expiresAt, String refreshToken, Instant refreshExpiresAt) {

    @Override
    public String toString() {
        return "LoggedIn[accessToken=******, expiresAt=" + expiresAt + ", refreshToken=******, refreshExpiresAt="
                + refreshExpiresAt + "]";
    }
}
