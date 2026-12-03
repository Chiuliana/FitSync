package com.fitsync.coaching.domain;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port: the user accounts, as Coaching needs them. A coach invites a client by email, and each side sees the
 * other's email, not an id. Implemented in {@code coaching.infrastructure} over {@code identity.contracts}.
 */
public interface UserDirectory {

    /** The client registered with this email; empty for an unknown email or an account that is not a client. */
    Optional<ClientId> findClientByEmail(String email);

    /** The emails of these users (coaches or clients); unknown ids are left out. */
    Map<UUID, String> emailsOf(Set<UUID> userIds);
}
