package com.fitsync.identity.contracts;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Identity's public view of user accounts (FR-01, FR-02), for the other modules: Coaching invites a client by email
 * and shows each side the other's email.
 */
public interface Accounts {

    /** The id of the client registered with this email; empty when there is none, or the account is not a client. */
    Optional<UUID> findClientByEmail(String email);

    /** The emails of these users; unknown ids are left out. */
    Map<UUID, String> emailsOf(Collection<UUID> userIds);
}
