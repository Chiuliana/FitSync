package com.fitsync.nutrition.domain;

import java.util.Optional;

/**
 * Port: the client's profile (FR-03), which the calorie target needs (FR-12). Implemented in Nutrition's
 * {@code infrastructure} by an adapter that asks {@code identity.contracts.Profiles}, so the domain never sees
 * Identity.
 */
public interface ClientProfiles {

    /** The profile, or empty when the client has not filled it in. */
    Optional<BodyProfile> find(ClientId client);
}
