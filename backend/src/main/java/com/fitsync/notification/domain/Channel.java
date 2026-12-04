package com.fitsync.notification.domain;

/** How a notification reaches the person (FR-24). Preferences per type and channel are Phase 2 (FR-25). */
public enum Channel {
    /** Listed in the app ({@code GET /notifications}). */
    IN_APP,
    /** Sent by email. */
    EMAIL
}
