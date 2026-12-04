package com.fitsync.notification.domain;

import java.util.Optional;

/** Port: a user's email address, as Identity knows it (FR-24). */
public interface Recipients {

    /** The user's email; empty when the account is unknown. */
    Optional<String> emailOf(UserId user);
}
