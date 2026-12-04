package com.fitsync.social.application;

import java.time.Instant;
import java.util.UUID;

/** Someone the user blocked (FR-19). */
public record BlockView(UUID userId, String email, Instant blockedAt) {
}
