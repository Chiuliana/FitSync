package com.fitsync.identity.application;

import java.util.UUID;

/** Result of a successful registration, in plain types for the web layer. */
public record RegisteredUser(UUID userId, String email, String role) {
}
