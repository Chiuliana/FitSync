package com.fitsync.social.domain;

/** Port: who coaches whom, as Coaching knows it (FR-20, the {@code COACH} level). */
public interface CoachDirectory {

    /** Whether {@code coach} is the active coach of {@code client}; a pending invitation does not count. */
    boolean isCoachOf(UserId coach, UserId client);
}
