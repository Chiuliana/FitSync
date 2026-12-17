package com.fitsync.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * <b>State pattern</b> (FR-22): the same action on a {@link Challenge} has a different outcome in each stage, because
 * the challenge hands it to its current {@link ChallengeState}.
 */
class ChallengeStateTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());          // the creator
    private static final UserId DAN = new UserId(UUID.randomUUID());          // invited, joined
    private static final UserId EVE = new UserId(UUID.randomUUID());          // invited, not joined yet
    private static final UserId CARL = new UserId(UUID.randomUUID());         // not in the challenge
    private static final LocalDate START = LocalDate.of(2026, 12, 21);
    private static final ChallengeGoal GOAL = ChallengeGoal.workoutsInDays(12, 30).orElseThrow();
    private static final LocalDate AFTER_END = START.plusDays(30);
    private static final Instant NOW = Instant.parse("2026-12-21T00:05:00Z");

    @Test
    void eachStatusHasItsOwnStateObject() {
        for (ChallengeStatus status : ChallengeStatus.values()) {
            assertThat(status.toState().status()).isEqualTo(status);
        }
        assertThat(ChallengeStatus.ACTIVE.toState()).isInstanceOf(Active.class);
    }

    @Test
    void inviting() {
        assertThat(in(ChallengeStatus.DRAFT).invite(ANA, CARL, NOW).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.INVITING));             // the first invitation opens it
        assertThat(in(ChallengeStatus.INVITING).invite(ANA, CARL, NOW).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.INVITING));
        assertRefused(ChallengeStatus.ACTIVE, c -> c.invite(ANA, CARL, NOW), SocialErrors.CHALLENGE_INVITE_CLOSED);
        assertRefused(ChallengeStatus.FINISHED, c -> c.invite(ANA, CARL, NOW), SocialErrors.CHALLENGE_INVITE_CLOSED);
        assertRefused(ChallengeStatus.CANCELLED, c -> c.invite(ANA, CARL, NOW), SocialErrors.CHALLENGE_INVITE_CLOSED);
    }

    @Test
    void joiningOnlyWhileInviting() {
        var inviting = in(ChallengeStatus.INVITING);
        assertThat(inviting.join(EVE).isSuccess()).isTrue();
        assertThat(inviting.participant(EVE).orElseThrow().hasJoined()).isTrue();

        assertRefused(ChallengeStatus.DRAFT, c -> c.join(EVE), SocialErrors.CHALLENGE_JOIN_CLOSED);
        assertRefused(ChallengeStatus.ACTIVE, c -> c.join(EVE), SocialErrors.CHALLENGE_JOIN_CLOSED);
        assertRefused(ChallengeStatus.FINISHED, c -> c.join(EVE), SocialErrors.CHALLENGE_JOIN_CLOSED);
        assertRefused(ChallengeStatus.CANCELLED, c -> c.join(EVE), SocialErrors.CHALLENGE_JOIN_CLOSED);
    }

    @Test
    void cancellingOnlyBeforeTheStart() {
        assertThat(in(ChallengeStatus.DRAFT).cancel(ANA).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.CANCELLED));
        assertThat(in(ChallengeStatus.INVITING).cancel(ANA).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.CANCELLED));
        assertRefused(ChallengeStatus.ACTIVE, c -> c.cancel(ANA), SocialErrors.CHALLENGE_CANCEL_CLOSED);
        assertRefused(ChallengeStatus.FINISHED, c -> c.cancel(ANA), SocialErrors.CHALLENGE_CANCEL_CLOSED);
        assertRefused(ChallengeStatus.CANCELLED, c -> c.cancel(ANA), SocialErrors.CHALLENGE_CANCEL_CLOSED);
    }

    @ParameterizedTest
    @EnumSource(ChallengeStatus.class)
    void placesAreWithdrawnOnlyWhileInviting(ChallengeStatus status) {
        var challenge = in(status);
        boolean open = status == ChallengeStatus.INVITING;

        assertThat(challenge.withdraw(DAN)).isEqualTo(open);                          // joined
        assertThat(challenge.withdraw(EVE)).isEqualTo(open);                          // only invited
        assertThat(challenge.withdraw(CARL)).isFalse();                               // never in it
        assertThat(challenge.involves(DAN)).isEqualTo(!open && status != ChallengeStatus.DRAFT);
        assertThat(challenge.status()).isEqualTo(status);
    }

    @Test
    void startingOnTheStartDate() {
        assertThat(in(ChallengeStatus.INVITING).start(START, NOW).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.ACTIVE));               // Ana and Dan joined
        assertThat(in(ChallengeStatus.DRAFT).start(START, NOW).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.CANCELLED));            // nobody was invited
        assertRefused(ChallengeStatus.ACTIVE, c -> c.start(START, NOW), SocialErrors.CHALLENGE_START_CLOSED);
        assertRefused(ChallengeStatus.FINISHED, c -> c.start(START, NOW), SocialErrors.CHALLENGE_START_CLOSED);
        assertRefused(ChallengeStatus.CANCELLED, c -> c.start(START, NOW), SocialErrors.CHALLENGE_START_CLOSED);
    }

    @Test
    void finishingOnlyWhenActive() {
        assertThat(in(ChallengeStatus.ACTIVE).finish(AFTER_END, NOW).map(Challenge::status))
                .isEqualTo(Result.success(ChallengeStatus.FINISHED));
        assertRefused(ChallengeStatus.DRAFT, c -> c.finish(AFTER_END, NOW), SocialErrors.CHALLENGE_FINISH_CLOSED);
        assertRefused(ChallengeStatus.INVITING, c -> c.finish(AFTER_END, NOW), SocialErrors.CHALLENGE_FINISH_CLOSED);
        assertRefused(ChallengeStatus.FINISHED, c -> c.finish(AFTER_END, NOW), SocialErrors.CHALLENGE_FINISH_CLOSED);
        assertRefused(ChallengeStatus.CANCELLED, c -> c.finish(AFTER_END, NOW), SocialErrors.CHALLENGE_FINISH_CLOSED);
    }

    @ParameterizedTest
    @EnumSource(ChallengeStatus.class)
    void workoutsCountFromTheStartDateUntilTheChallengeIsOver(ChallengeStatus status) {
        var challenge = in(status);
        // On the start date the job may not have run yet, so a draft or an inviting challenge counts too.
        boolean over = status == ChallengeStatus.FINISHED || status == ChallengeStatus.CANCELLED;

        assertThat(challenge.recordWorkout(ANA, START.minusDays(1))).isFalse();
        assertThat(challenge.recordWorkout(ANA, START)).isEqualTo(!over);             // Ana is in every stage
        assertThat(challenge.recordWorkout(EVE, START)).isFalse();                    // Eve has not joined
        assertThat(challenge.participant(ANA).orElseThrow().workouts()).isEqualTo(over ? 0 : 1);
    }

    /** A challenge in the given stage: Ana created it, Dan joined, Eve is invited (not in a draft: nobody is). */
    private static Challenge in(ChallengeStatus status) {
        var participants = status == ChallengeStatus.DRAFT
                ? List.of(ChallengeParticipant.joined(ANA))
                : List.of(ChallengeParticipant.joined(ANA), ChallengeParticipant.joined(DAN),
                        ChallengeParticipant.invited(EVE));
        return Challenge.reconstitute(ChallengeId.newId(), ANA, GOAL, START, NOW, status, participants);
    }

    private static void assertRefused(ChallengeStatus status, java.util.function.Function<Challenge,
            Result<Challenge>> action, DomainError error) {
        var challenge = in(status);
        var before = challenge.participants().stream().map(p -> p.status() + "/" + p.workouts()).toList();

        assertThat(action.apply(challenge)).isEqualTo(Result.failure(error));
        assertThat(challenge.status()).isEqualTo(status);                         // a refusal changes nothing
        assertThat(challenge.participants().stream().map(p -> p.status() + "/" + p.workouts()).toList())
                .isEqualTo(before);
        assertThat(challenge.pullDomainEvents()).isEmpty();
    }
}
