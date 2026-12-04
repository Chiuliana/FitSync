package com.fitsync.reporting.infrastructure;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
import com.fitsync.reporting.domain.GoalLookup;
import com.fitsync.reporting.domain.UserId;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implements {@link GoalLookup} with Identity's public {@code Profiles} contract. */
@Component
class ReportingGoalLookup implements GoalLookup {

    private final Profiles profiles;

    ReportingGoalLookup(Profiles profiles) {
        this.profiles = profiles;
    }

    @Override
    public Optional<String> goalOf(UserId client) {
        return profiles.find(client.value()).map(ClientProfile::goal);
    }
}
