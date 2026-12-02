package com.fitsync.identity.application;

import java.time.Instant;

/** Result of a successful login: the access token the client sends with every request. */
public record LoggedIn(String accessToken, Instant expiresAt) {

    @Override
    public String toString() {
        return "LoggedIn[accessToken=******, expiresAt=" + expiresAt + "]";
    }
}
