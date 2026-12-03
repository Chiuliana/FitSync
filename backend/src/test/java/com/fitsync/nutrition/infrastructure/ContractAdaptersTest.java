package com.fitsync.nutrition.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.identity.contracts.ClientProfile;
import com.fitsync.identity.contracts.Profiles;
import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.metrics.contracts.LatestBodyWeight;
import com.fitsync.nutrition.domain.ActivityLevel;
import com.fitsync.nutrition.domain.BodyProfile;
import com.fitsync.nutrition.domain.ClientId;
import com.fitsync.nutrition.domain.Goal;
import com.fitsync.nutrition.domain.Sex;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-12: Nutrition reads Identity and Body Metrics only through their contracts, translating at the border. */
class ContractAdaptersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final LocalDate BORN = LocalDate.of(1996, 6, 15);

    @Test
    void translatesTheProfileIntoNutritionsOwnTypes() {
        Profiles identity = id -> Optional.of(new ClientProfile(id, BORN, "FEMALE", 165, "MODERATE", "CUT"));

        assertThat(new IdentityClientProfiles(identity).find(new ClientId(ANA)))
                .hasValue(new BodyProfile(BORN, Sex.FEMALE, 165, ActivityLevel.MODERATE, Goal.CUT));
    }

    @Test
    void aMissingProfileOrANameNutritionDoesNotKnowGivesNoProfile() {
        Profiles none = id -> Optional.empty();
        assertThat(new IdentityClientProfiles(none).find(new ClientId(ANA))).isEmpty();

        for (var profile : new ClientProfile[] {
                new ClientProfile(ANA, BORN, "OTHER", 165, "MODERATE", "CUT"),
                new ClientProfile(ANA, BORN, "FEMALE", 165, "EXTREME", "CUT"),
                new ClientProfile(ANA, BORN, "FEMALE", 165, "MODERATE", "RECOMPOSITION")}) {
            assertThat(new IdentityClientProfiles(id -> Optional.of(profile)).find(new ClientId(ANA))).isEmpty();
        }
    }

    @Test
    void usesTheSevenDayAverageNotTheLastWeighIn() {
        BodyWeights metrics = id -> Optional.of(new LatestBodyWeight(id, LocalDate.of(2026, 12, 3),
                new BigDecimal("61.20"), new BigDecimal("60.40")));       // a salty day: +0.8 kg on the scale

        assertThat(new MetricsClientWeights(metrics).currentKg(new ClientId(ANA))).hasValue(new BigDecimal("60.40"));
        assertThat(new MetricsClientWeights(id -> Optional.empty()).currentKg(new ClientId(ANA))).isEmpty();
    }
}
