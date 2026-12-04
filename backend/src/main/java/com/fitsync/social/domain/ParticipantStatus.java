package com.fitsync.social.domain;

/** Where a person stands in a challenge (FR-22). */
public enum ParticipantStatus {
    /** Invited by the creator, has not joined yet. Their workouts do not count. */
    INVITED,
    /** Takes part: their workouts count while the challenge is active. */
    JOINED
}
