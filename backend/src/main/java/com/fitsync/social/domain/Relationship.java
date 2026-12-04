package com.fitsync.social.domain;

/** How the person looking at a client's data is related to that client (FR-20). */
public enum Relationship {
    /** The client themselves. */
    SELF,
    /** The client's active coach. */
    COACH,
    /** A client with an accepted friendship; a request still waiting does not count. */
    FRIEND,
    /** Any other signed-in user. */
    STRANGER
}
