package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-22: a challenge from creation to its results, and the rules that hold in every stage. */
class ChallengeTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());
    private static final UserId EVE = new UserId(UUID.randomUUID());
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    private static final LocalDate START = LocalDate.of(2026, 12, 21);
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final ChallengeGoal threeInSevenDays = ChallengeGoal.workoutsInDays(3, 7).orElseThrow();
    private final Challenge challenge =
            Challenge.create(ChallengeId.newId(), ANA, threeInSevenDays, START, TODAY, NOW).orElseThrow();

    @Test
    void aNewChallengeIsADraftWithTheCreatorIn() {
        assertThat(challenge.status()).isEqualTo(ChallengeStatus.DRAFT);
        assertThat(challenge.creatorId()).isEqualTo(ANA);
        assertThat(challenge.goal()).isEqualTo(new ChallengeGoal(ChallengeType.WORKOUT_COUNT, 3, 7));
        assertThat(challenge.startDate()).isEqualTo(START);
        assertThat(challenge.endDate()).isEqualTo(LocalDate.of(2026, 12, 27));       // 7 days, both ends included
        assertThat(challenge.createdAt()).isEqualTo(NOW);
        assertThat(challenge.participants()).singleElement().satisfies(creator -> {
            assertThat(creator.userId()).isEqualTo(ANA);
            assertThat(creator.status()).isEqualTo(ParticipantStatus.JOINED);
            assertThat(creator.workouts()).isZero();
        });
    }

    @Test
    void theWholeLifeOfAChallenge() {
        challenge.invite(ANA, DAN, NOW).orElseThrow();
        challenge.invite(ANA, EVE, NOW).orElseThrow();
        challenge.join(DAN).orElseThrow();                                           // Eve never joins
        assertThat(challenge.involves(EVE)).isTrue();
        assertThat(challenge.pullDomainEvents()).containsExactly(                     // each invitation is an event
                new ChallengeInvited(challenge.id(), ANA, DAN, threeInSevenDays, START, NOW),
                new ChallengeInvited(challenge.id(), ANA, EVE, threeInSevenDays, START, NOW));

        challenge.start(START, NOW).orElseThrow();
        assertThat(challenge.pullDomainEvents()).containsExactly(
                new ChallengeStarted(challenge.id(), List.of(ANA, DAN), START, challenge.endDate(), NOW));

        for (int workout = 0; workout < 3; workout++) {
            assertThat(challenge.recordWorkout(DAN, START)).isTrue();
        }
        assertThat(challenge.recordWorkout(ANA, START)).isTrue();
        assertThat(challenge.recordWorkout(EVE, START)).isFalse();                          // invited, never joined
        assertThat(challenge.recordWorkout(new UserId(UUID.randomUUID()), START)).isFalse();

        assertThat(challenge.recordWorkout(DAN, START.minusDays(1))).isFalse();       // before the start date
        assertThat(challenge.recordWorkout(DAN, challenge.endDate().plusDays(1))).isFalse();  // after the end date
        assertThat(challenge.recordWorkout(ANA, challenge.endDate())).isTrue();      // the last day counts
        assertThat(challenge.finish(challenge.endDate(), NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_TOO_EARLY));
        challenge.finish(challenge.endDate().plusDays(1), NOW).orElseThrow();

        assertThat(challenge.status()).isEqualTo(ChallengeStatus.FINISHED);
        assertThat(challenge.pullDomainEvents()).containsExactly(
                new ChallengeFinished(challenge.id(), List.of(ANA, DAN), List.of(DAN), NOW));
        assertThat(challenge.participants()).extracting(ChallengeParticipant::workouts).containsExactly(2, 3, 0);
    }

    @Test
    void withFewerThanTwoPeopleItIsCalledOffAtTheStart() {
        challenge.invite(ANA, DAN, NOW).orElseThrow();                                    // Dan never joins
        challenge.pullDomainEvents();

        assertThat(challenge.start(START.minusDays(1), NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_TOO_EARLY));
        challenge.start(START, NOW).orElseThrow();

        assertThat(challenge.status()).isEqualTo(ChallengeStatus.CANCELLED);
        assertThat(challenge.pullDomainEvents()).isEmpty();
    }

    @Test
    void aDraftCannotStartEarlyEither() {
        assertThat(challenge.start(START.minusDays(1), NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_TOO_EARLY));
        assertThat(challenge.status()).isEqualTo(ChallengeStatus.DRAFT);
    }

    @Test
    void onlyTheCreatorInvitesAndCancels() {
        assertThat(challenge.invite(DAN, EVE, NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR));
        challenge.invite(ANA, DAN, NOW).orElseThrow();
        assertThat(challenge.invite(DAN, EVE, NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR));
        assertThat(challenge.cancel(DAN)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR));
        assertThat(challenge.status()).isEqualTo(ChallengeStatus.INVITING);
    }

    @Test
    void everyPersonIsInvitedOnceAndJoinsOnce() {
        assertThat(challenge.invite(ANA, ANA, NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_INVITE_SELF));
        challenge.invite(ANA, DAN, NOW).orElseThrow();
        assertThat(challenge.invite(ANA, DAN, NOW)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_ALREADY_INVITED));

        challenge.join(DAN).orElseThrow();
        assertThat(challenge.join(DAN)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_ALREADY_JOINED));
        assertThat(challenge.join(ANA)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_ALREADY_JOINED));
        assertThat(challenge.join(EVE)).isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FOUND));
    }

    @Test
    void aChallengeCannotStartInThePast() {
        assertThat(Challenge.create(ChallengeId.newId(), ANA, threeInSevenDays, TODAY.minusDays(1), TODAY, NOW))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_START_IN_PAST));
        assertThat(Challenge.create(ChallengeId.newId(), ANA, threeInSevenDays, TODAY, TODAY, NOW).isSuccess())
                .isTrue();
    }

    @Test
    void theGoalMustBeReasonable() {
        assertThat(ChallengeGoal.workoutsInDays(12, 30).orElseThrow().type()).isEqualTo(ChallengeType.WORKOUT_COUNT);
        assertThat(ChallengeGoal.workoutsInDays(100, 365).isSuccess()).isTrue();
        for (int[] bad : new int[][] {{0, 30}, {101, 30}, {12, 0}, {12, 366}}) {
            assertThat(ChallengeGoal.workoutsInDays(bad[0], bad[1]))
                    .isEqualTo(Result.failure(SocialErrors.CHALLENGE_GOAL_INVALID));
        }
        assertThatIllegalArgumentException().isThrownBy(() -> new ChallengeGoal(ChallengeType.WORKOUT_COUNT, 0, 30));
        assertThatIllegalArgumentException().isThrownBy(() -> new ChallengeGoal(null, 12, 30));
    }

    @Test
    void aStoredChallengeMustMakeSense() {
        var id = ChallengeId.newId();
        var goal = threeInSevenDays;
        assertThat(Challenge.reconstitute(id, ANA, goal, START, NOW, ChallengeStatus.ACTIVE,
                List.of(ChallengeParticipant.joined(ANA), ChallengeParticipant.reconstitute(DAN, ParticipantStatus.JOINED, 2)))
                .participants()).extracting(ChallengeParticipant::workouts).containsExactly(0, 2);

        assertThatIllegalArgumentException().isThrownBy(() ->                          // the creator is missing
                Challenge.reconstitute(id, ANA, goal, START, NOW, ChallengeStatus.DRAFT, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() ->                          // the creator only invited
                Challenge.reconstitute(id, ANA, goal, START, NOW, ChallengeStatus.DRAFT,
                        List.of(ChallengeParticipant.invited(ANA))));
        assertThatIllegalArgumentException().isThrownBy(() ->                          // the same person twice
                Challenge.reconstitute(id, ANA, goal, START, NOW, ChallengeStatus.INVITING,
                        List.of(ChallengeParticipant.joined(ANA), ChallengeParticipant.joined(DAN),
                                ChallengeParticipant.invited(DAN))));
        assertThatIllegalArgumentException().isThrownBy(() ->
                ChallengeParticipant.reconstitute(DAN, ParticipantStatus.JOINED, -1));
        assertThatIllegalArgumentException().isThrownBy(() ->
                ChallengeParticipant.reconstitute(DAN, ParticipantStatus.INVITED, 1));
    }

    @Test
    void aDeletedUserLosesTheirPlaceButTheCreatorCannotLeave() {
        var challenge = Challenge.reconstitute(ChallengeId.newId(), ANA, threeInSevenDays, START, NOW,
                ChallengeStatus.ACTIVE, List.of(ChallengeParticipant.joined(ANA), ChallengeParticipant.joined(DAN)));

        challenge.removeDeletedUser(DAN);

        assertThat(challenge.participants()).extracting(ChallengeParticipant::userId).containsExactly(ANA);
        assertThatIllegalArgumentException().isThrownBy(() -> challenge.removeDeletedUser(ANA));
    }

    @Test
    void idsAreValues() {
        var uuid = UUID.randomUUID();
        assertThat(new ChallengeId(uuid)).isEqualTo(new ChallengeId(uuid)).hasToString(uuid.toString());
        assertThat(ChallengeId.newId()).isNotEqualTo(ChallengeId.newId());
    }
}
