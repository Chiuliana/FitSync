package com.fitsync.coaching.domain;

/** Where a plan assignment stands. A client follows one plan at a time. */
public enum AssignmentStatus {
    /** The plan the client follows now. */
    ACTIVE,
    /** A newer plan took its place; kept as history. */
    REPLACED
}
