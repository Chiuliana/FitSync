package com.fitsync.reporting.domain;

import java.util.Optional;

/** Port: a client's goal from their profile (Identity): CUT, BULK or MAINTAIN. */
public interface GoalLookup {

    /** Empty while the client has not filled in their profile. */
    Optional<String> goalOf(UserId client);
}
