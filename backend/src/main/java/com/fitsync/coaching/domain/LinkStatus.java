package com.fitsync.coaching.domain;

/** Where a coach–client link stands. A pending link is answered once; an active one can be ended. */
public enum LinkStatus {
    /** The coach invited the client; the client has not answered. */
    PENDING,
    /** The client accepted: the coach may assign plans, see progress and review suggestions (FR-17, FR-18). */
    ACTIVE,
    /** The client declined. The coach may invite again. */
    DECLINED,
    /** The coach or the client ended an active link: the coach sees nothing any more. The coach may invite again. */
    ENDED;

    /** A link that blocks a second invitation from the same coach. */
    public boolean isLive() {
        return this == PENDING || this == ACTIVE;
    }
}
