package com.fitsync.social.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.DataType;
import com.fitsync.social.domain.PrivacySettings;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.Visibility;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-20: reading and changing one's own privacy settings. */
class PrivacyHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();

    private final InMemoryPrivacySettings store = new InMemoryPrivacySettings();
    private final GetPrivacyHandler get = new GetPrivacyHandler(store);
    private final ChangePrivacyHandler change = new ChangePrivacyHandler(store);

    @Test
    void everythingIsPrivateUntilTheClientChangesIt() {
        assertThat(get.handle(ANA).visibility()).containsExactly(
                Map.entry("WEIGHT", "PRIVATE"), Map.entry("PHOTOS", "PRIVATE"),
                Map.entry("WORKOUTS", "PRIVATE"), Map.entry("NUTRITION", "PRIVATE"));
        assertThat(store.saves).isZero();                                     // reading writes nothing
    }

    @Test
    void changesOnlyTheKindsListedIgnoringLetterCase() {
        var changed = change.handle(new ChangePrivacyCommand(ANA, Map.of("weight", "friends", "WORKOUTS", " Public ")))
                .orElseThrow();

        assertThat(changed.visibility()).containsExactly(
                Map.entry("WEIGHT", "FRIENDS"), Map.entry("PHOTOS", "PRIVATE"),
                Map.entry("WORKOUTS", "PUBLIC"), Map.entry("NUTRITION", "PRIVATE"));
        assertThat(get.handle(ANA)).isEqualTo(changed);

        change.handle(new ChangePrivacyCommand(ANA, Map.of("NUTRITION", "COACH"))).orElseThrow();
        assertThat(get.handle(ANA).visibility())
                .containsEntry("WEIGHT", "FRIENDS")                           // kept from the first change
                .containsEntry("NUTRITION", "COACH");
        assertThat(change.commandType()).isEqualTo(ChangePrivacyCommand.class);
    }

    @Test
    void eachClientHasTheirOwnSettings() {
        change.handle(new ChangePrivacyCommand(ANA, Map.of("WEIGHT", "PUBLIC"))).orElseThrow();

        assertThat(get.handle(DAN).visibility()).containsEntry("WEIGHT", "PRIVATE");
    }

    @Test
    void oneUnknownNameChangesNothing() {
        var badLevel = new LinkedHashMap<String, String>();
        badLevel.put("WEIGHT", "PUBLIC");                                     // fine on its own
        badLevel.put("WORKOUTS", "EVERYONE");

        assertThat(change.handle(new ChangePrivacyCommand(ANA, badLevel)))
                .isEqualTo(Result.failure(SocialErrors.VISIBILITY_UNKNOWN));
        assertThat(change.handle(new ChangePrivacyCommand(ANA, Map.of("STEPS", "PUBLIC"))))
                .isEqualTo(Result.failure(SocialErrors.DATA_TYPE_UNKNOWN));
        assertThat(change.handle(new ChangePrivacyCommand(ANA, Map.of("STEPS", "EVERYONE"))))
                .isEqualTo(Result.failure(SocialErrors.DATA_TYPE_UNKNOWN));    // the kind of data is checked first
        var noLevel = new HashMap<String, String>();
        noLevel.put("WEIGHT", null);
        assertThat(change.handle(new ChangePrivacyCommand(ANA, noLevel)))
                .isEqualTo(Result.failure(SocialErrors.VISIBILITY_UNKNOWN));

        assertThat(store.saves).isZero();
        assertThat(get.handle(ANA).visibility()).containsEntry("WEIGHT", "PRIVATE");
    }

    @Test
    void anEmptyChangeKeepsEverything() {
        assertThat(change.handle(new ChangePrivacyCommand(ANA, null)).orElseThrow()).isEqualTo(get.handle(ANA));
        assertThat(change.handle(new ChangePrivacyCommand(ANA, Map.of())).orElseThrow()).isEqualTo(get.handle(ANA));
    }

    private static final class InMemoryPrivacySettings implements PrivacySettingsRepository {
        final Map<UserId, Map<DataType, Visibility>> rows = new HashMap<>();
        int saves;

        @Override
        public PrivacySettings findByUser(UserId user) {
            return PrivacySettings.reconstitute(user, rows.getOrDefault(user, Map.of()));
        }

        @Override
        public void save(PrivacySettings settings) {
            rows.put(settings.userId(), settings.levels());
            saves++;
        }
    }
}
