package com.fitsync.identity.application;

import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.UserId;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Reads a user's profile (FR-03). A query changes nothing, so it is called directly instead of going
 * through the command dispatcher and its transaction.
 */
public final class GetProfileHandler {

    private final ProfileRepository profiles;
    private final Clock clock;

    public GetProfileHandler(ProfileRepository profiles, Clock clock) {
        this.profiles = profiles;
        this.clock = clock;
    }

    public Result<ProfileView> handle(GetProfileQuery query) {
        return profiles.findByUserId(new UserId(query.userId()))
                .map(profile -> Result.success(ProfileView.of(profile, LocalDate.now(clock))))
                .orElseGet(() -> Result.failure(IdentityErrors.PROFILE_NOT_FOUND));
    }
}
