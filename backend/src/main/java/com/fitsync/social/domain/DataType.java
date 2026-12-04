package com.fitsync.social.domain;

/** The kinds of personal data a client can share, each with its own visibility (FR-20). */
public enum DataType {
    /** Body weight readings (Body Metrics). */
    WEIGHT,
    /** Progress photos. Stored as a setting now; the photos themselves come with Media (future work). */
    PHOTOS,
    /** Completed workouts (Training). */
    WORKOUTS,
    /** Meals and calories (Nutrition). */
    NUTRITION
}
