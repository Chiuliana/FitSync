package com.fitsync.identity.infrastructure;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.UserId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implements the module's public {@link Profiles} contract and translates a {@code Profile} into the contract's plain
 * record, so Identity's classes never leave the module.
 */
@Component
class ProfilesAdapter implements Profiles {

    private final ProfileRepository profiles;

    ProfilesAdapter(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<ClientProfile> find(UUID userId) {
        return profiles.findByUserId(new UserId(userId)).map(profile -> new ClientProfile(userId,
                profile.birthDate().value(), profile.sex().name(), profile.height().cm(),
                profile.activityLevel().name(), profile.goal().name()));
    }
}
