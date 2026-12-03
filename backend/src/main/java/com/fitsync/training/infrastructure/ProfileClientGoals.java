package com.fitsync.training.infrastructure;

import com.fitsync.identity.contracts.Profiles;
import com.fitsync.training.domain.ClientGoals;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Goal;
import java.util.Arrays;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements Training's {@link ClientGoals} port by asking Identity's public {@link Profiles} contract, and
 * translates the goal's name into Training's own {@link Goal} (FR-03, FR-09). This is the only Training class that
 * knows Identity, and it knows only Identity's {@code contracts}.
 * <p>
 * A client without a profile, or with a goal name Training does not know (one added to Identity later), gets
 * {@link Goal#DEFAULT}: a suggestion with the maintenance family is better than no suggestion.
 */
@Component
class ProfileClientGoals implements ClientGoals {

    private final Profiles profiles;

    ProfileClientGoals(Profiles profiles) {
        this.profiles = profiles;
    }

    @Override
    public Goal goalOf(ClientId client) {
        return profiles.find(client.value())
                .flatMap(profile -> Arrays.stream(Goal.values())
                        .filter(goal -> goal.name().equals(profile.goal()))
                        .findFirst())
                .orElse(Goal.DEFAULT);
    }
}
