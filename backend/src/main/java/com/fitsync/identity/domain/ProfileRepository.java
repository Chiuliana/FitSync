package com.fitsync.identity.domain;

import java.util.Optional;

/** Port: where profiles are kept. Saving a profile for a user who already has one replaces it. */
public interface ProfileRepository {

    Optional<Profile> findByUserId(UserId userId);

    void save(Profile profile);
}
