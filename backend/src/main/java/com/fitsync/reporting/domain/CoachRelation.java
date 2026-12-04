package com.fitsync.reporting.domain;

/** Port: whether a coach coaches a client (Coaching). */
public interface CoachRelation {

    /** A pending invitation does not count. */
    boolean isActiveCoachOf(UserId coach, UserId client);
}
