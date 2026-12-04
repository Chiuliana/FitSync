package com.fitsync.social.domain;

/** Where a friendship stands (FR-19). Blocking is kept apart, in {@link Block}. */
public enum FriendshipStatus {
    /** One person asked; the other has not answered. */
    PENDING,
    /** The other person accepted: they are friends. */
    ACCEPTED,
    /** The other person said no. Either of them may ask again later. */
    REJECTED;

    /** A friendship that stops a second request between the same two people, in either direction. */
    public boolean isLive() {
        return this != REJECTED;
    }
}
