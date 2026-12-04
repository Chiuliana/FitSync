package com.fitsync.notification.domain;

/** How a notification reaches the person (FR-24). The person chooses the channels per type (FR-25). */
public enum Channel {
    /** Listed in the app ({@code GET /notifications}). */
    IN_APP,
    /** Sent by email. */
    EMAIL
}
