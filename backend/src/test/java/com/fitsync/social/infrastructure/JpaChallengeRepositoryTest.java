package com.fitsync.social.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeGoal;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeParticipant;
import com.fitsync.social.domain.ChallengeStatus;
import com.fitsync.social.domain.ParticipantStatus;
import com.fitsync.social.domain.UserId;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Challenges against a real PostgreSQL (FR-22). */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaChallengeRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    private static final LocalDate START = LocalDate.of(2026, 12, 21);
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    @Autowired
    JpaChallengeRepository challenges;

    @Autowired
    PlatformTransactionManager transactions;

    private final UserId ana = new UserId(UUID.randomUUID());
    private final UserId dan = new UserId(UUID.randomUUID());
    private final UserId eve = new UserId(UUID.randomUUID());

    @Test
    void savesTheChallengeWithItsStageAndParticipantsInOrder() {
        var challenge = newChallenge(ana, NOW);
        challenge.invite(ana, dan, NOW).orElseThrow();
        challenge.invite(ana, eve, NOW).orElseThrow();
        challenge.join(dan).orElseThrow();
        challenges.save(challenge);

        var found = challenges.findById(challenge.id()).orElseThrow();
        assertThat(found.status()).isEqualTo(ChallengeStatus.INVITING);
        assertThat(found.creatorId()).isEqualTo(ana);
        assertThat(found.goal()).isEqualTo(ChallengeGoal.workoutsInDays(3, 7).orElseThrow());
        assertThat(found.startDate()).isEqualTo(START);
        assertThat(found.createdAt()).isEqualTo(NOW);
        assertThat(found.participants()).extracting(ChallengeParticipant::userId, ChallengeParticipant::status)
                .containsExactly(tuple(ana, ParticipantStatus.JOINED), tuple(dan, ParticipantStatus.JOINED),
                        tuple(eve, ParticipantStatus.INVITED));
        assertThat(challenges.findById(ChallengeId.newId())).isEmpty();
    }

    @Test
    void savingAgainKeepsTheProgressAndTheNewStage() {
        var challenge = newChallenge(ana, NOW);
        challenge.invite(ana, dan, NOW).orElseThrow();
        challenge.join(dan).orElseThrow();
        challenges.save(challenge);

        var loaded = challenges.findById(challenge.id()).orElseThrow();
        loaded.start(START, NOW).orElseThrow();
        loaded.recordWorkout(dan, START);
        loaded.recordWorkout(dan, START);
        challenges.save(loaded);

        var found = challenges.findById(challenge.id()).orElseThrow();
        assertThat(found.status()).isEqualTo(ChallengeStatus.ACTIVE);
        assertThat(found.participants()).extracting(ChallengeParticipant::workouts).containsExactly(0, 2);
    }

    @Test
    void findsTheChallengesAUserIsInTheLatestFirst() {
        var older = newChallenge(ana, NOW);
        older.invite(ana, dan, NOW).orElseThrow();
        challenges.save(older);
        var newer = newChallenge(dan, NOW.plusSeconds(60));
        challenges.save(newer);
        challenges.save(newChallenge(eve, NOW));                                    // not Dan's

        assertThat(challenges.findByUser(dan)).extracting(Challenge::id).containsExactly(newer.id(), older.id());
        assertThat(challenges.findByUser(ana)).extracting(Challenge::id).containsExactly(older.id());
    }

    @Test
    void findsWhatTheScheduledJobAndTheWorkoutListenerNeed() {
        var dueDraft = newChallenge(ana, NOW);
        challenges.save(dueDraft);
        var started = newChallenge(ana, NOW);
        started.invite(ana, dan, NOW).orElseThrow();
        started.join(dan).orElseThrow();
        started.start(START, NOW).orElseThrow();
        challenges.save(started);
        var later = Challenge.create(ChallengeId.newId(), ana, ChallengeGoal.workoutsInDays(3, 7).orElseThrow(),
                START.plusDays(1), TODAY, NOW).orElseThrow();
        challenges.save(later);

        var over = newChallenge(ana, NOW);
        over.cancel(ana).orElseThrow();
        challenges.save(over);

        new TransactionTemplate(transactions).executeWithoutResult(_ -> {
            assertThat(challenges.findStartedForChange(START)).extracting(Challenge::id)
                    .contains(dueDraft.id(), started.id()).doesNotContain(later.id(), over.id());
            assertThat(challenges.findStartedByUserForChange(dan, START)).extracting(Challenge::id)
                    .containsExactly(started.id());
            assertThat(challenges.findStartedByUserForChange(dan, START.minusDays(1))).isEmpty();
            assertThat(challenges.findStartedByUserForChange(ana, START)).extracting(Challenge::id)
                    .containsExactlyInAnyOrder(dueDraft.id(), started.id());               // the job has not run yet
            assertThat(challenges.findStartedByUserForChange(eve, START)).isEmpty();
            assertThat(challenges.findByUserForChange(ana)).extracting(Challenge::id)
                    .containsExactlyInAnyOrder(dueDraft.id(), started.id(), later.id(), over.id());
        });
    }

    @Test
    void loadingForChangeNeedsTheTransactionThatWillSave() {
        assertThatThrownBy(() -> challenges.findForChange(ChallengeId.newId()))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private Challenge newChallenge(UserId creator, Instant createdAt) {
        return Challenge.create(ChallengeId.newId(), creator, ChallengeGoal.workoutsInDays(3, 7).orElseThrow(),
                START, TODAY, createdAt).orElseThrow();
    }
}
