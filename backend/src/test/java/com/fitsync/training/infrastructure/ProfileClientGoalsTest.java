package com.fitsync.training.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
import com.fitsync.training.domain.ClientId;
import com.fitsync.training.domain.Goal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-03, FR-09: Training reads the client's goal through Identity's contract and translates it at the border. */
class ProfileClientGoalsTest {

    private static final UUID ANA = UUID.randomUUID();

    @Test
    void translatesTheProfilesGoalIntoTrainingsOwn() {
        assertThat(goalWhenProfileSays("CUT")).isEqualTo(Goal.CUT);
        assertThat(goalWhenProfileSays("BULK")).isEqualTo(Goal.BULK);
        assertThat(goalWhenProfileSays("MAINTAIN")).isEqualTo(Goal.MAINTAIN);
    }

    @Test
    void aClientWithoutAProfileOrWithAGoalTrainingDoesNotKnowGetsTheDefault() {
        Profiles none = userId -> Optional.empty();

        assertThat(new ProfileClientGoals(none).goalOf(new ClientId(ANA))).isEqualTo(Goal.DEFAULT);
        assertThat(goalWhenProfileSays("RECOMPOSITION")).isEqualTo(Goal.DEFAULT);   // added to Identity one day
    }

    private static Goal goalWhenProfileSays(String goal) {
        Profiles profiles = userId -> Optional.of(new ClientProfile(userId, LocalDate.of(2000, 6, 15), "FEMALE", 168,
                "MODERATE", goal));
        return new ProfileClientGoals(profiles).goalOf(new ClientId(ANA));
    }
}
