package com.fitsync.social.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.application.AdvanceChallengesCommand;
import com.fitsync.social.application.CancelChallengeCommand;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeGoal;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeStatus;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserId;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Two actions on one challenge at the same moment (FR-22): the second waits for the first, then the challenge's new
 * state decides about it. Without the lock, the second would decide on the old state and overwrite the first.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ChallengeConcurrencyTest {

    @Autowired
    CommandDispatcher commands;

    @Autowired
    JpaChallengeRepository challenges;

    @Autowired
    PlatformTransactionManager transactions;

    @Autowired
    EntityManager entityManager;

    @Autowired
    Clock clock;

    private final UserId ana = new UserId(UUID.randomUUID());
    private final UserId dan = new UserId(UUID.randomUUID());
    private ChallengeId id;

    @BeforeEach
    void aChallengeDueToStartToday() {
        var today = LocalDate.now(clock);
        var challenge = Challenge.create(ChallengeId.newId(), ana, ChallengeGoal.workoutsInDays(3, 7).orElseThrow(),
                today, today, clock.instant()).orElseThrow();
        challenge.invite(ana, dan, clock.instant()).orElseThrow();
        challenge.join(dan).orElseThrow();
        challenges.save(challenge);
        id = challenge.id();
    }

    @Test
    void aChallengeCancelledWhileTheJobRunsStaysCancelled() throws Exception {
        whileUncommitted(() -> commands.dispatch(cancel()),
                () -> commands.dispatch(new AdvanceChallengesCommand()));

        assertThat(status()).isEqualTo(ChallengeStatus.CANCELLED);
    }

    @Test
    void cancellingAChallengeTheJobHasJustStartedIsRefused() throws Exception {
        var cancelled = whileUncommitted(() -> commands.dispatch(new AdvanceChallengesCommand()),
                () -> commands.dispatch(cancel()));

        assertThat(cancelled).isEqualTo(Result.failure(SocialErrors.CHALLENGE_CANCEL_CLOSED));
        assertThat(status()).isEqualTo(ChallengeStatus.ACTIVE);
    }

    /** Runs {@code first}, then {@code second} in another thread, which must wait until the first one commits. */
    private <T> T whileUncommitted(Runnable first, Supplier<T> second) throws Exception {
        CompletableFuture<T> waiting = new TransactionTemplate(transactions).execute(_ -> {
            first.run();
            entityManager.flush();
            var started = CompletableFuture.supplyAsync(second);
            assertThatThrownBy(() -> started.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return started;
        });
        return waiting.get(10, TimeUnit.SECONDS);
    }

    private CancelChallengeCommand cancel() {
        return new CancelChallengeCommand(ana.value(), id.value());
    }

    private ChallengeStatus status() {
        return challenges.findById(id).orElseThrow().status();
    }
}
