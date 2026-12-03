package com.fitsync.nutrition.infrastructure;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
import com.fitsync.nutrition.domain.ActivityLevel;
import com.fitsync.nutrition.domain.BodyProfile;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.ClientProfiles;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.Sex;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements Nutrition's {@link ClientProfiles} port by asking Identity's public {@link Profiles} contract,
 * and translates the profile's names into Nutrition's own {@link Sex}, {@link ActivityLevel} and {@link Goal}
 * (FR-03, FR-12). A profile with a name Nutrition does not know (one added to Identity later) is treated as no
 * profile: a target built on a guess would be wrong without anyone noticing.
 */
@Component
class IdentityClientProfiles implements ClientProfiles {

    private final Profiles profiles;

    IdentityClientProfiles(Profiles profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<BodyProfile> find(ClientId client) {
        return profiles.find(client.value()).flatMap(IdentityClientProfiles::translate);
    }

    private static Optional<BodyProfile> translate(ClientProfile profile) {
        var sex = named(Sex.values(), profile.sex());
        var activity = named(ActivityLevel.values(), profile.activityLevel());
        var goal = named(Goal.values(), profile.goal());
        if (sex.isEmpty() || activity.isEmpty() || goal.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new BodyProfile(profile.birthDate(), sex.get(), profile.heightCm(), activity.get(),
                goal.get()));
    }

    private static <E extends Enum<E>> Optional<E> named(E[] values, String name) {
        return Arrays.stream(values).filter(value -> value.name().equals(name)).findFirst();
    }
}
