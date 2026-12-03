package com.fitsync.social.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** The people who can have friends, read from Identity (FR-19). */
public interface UserDirectory {

    /** The client registered with this email; empty for an unknown email or an account that is not a client. */
    Optional<UserId> findClientByEmail(String email);

    /** The emails of these users; unknown ids are left out. */
    Map<UUID, String> emailsOf(Set<UUID> userIds);
}
