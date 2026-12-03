package com.fitsync.coaching.domain;

/** Where a coach–client link stands. Only a pending link can change, and only once. */
public enum LinkStatus {
    /** The coach invited the client; the client has not answered. */
    PENDING,
    /** The client accepted: the coach may assign plans, see progress and review suggestions (FR-17, FR-18). */
    ACTIVE,
    /** The client declined. The coach may invite again. */
    DECLINED;

    /** A link that blocks a second invitation from the same coach. */
    public boolean isLive() {
        return this != DECLINED;
    }
}
