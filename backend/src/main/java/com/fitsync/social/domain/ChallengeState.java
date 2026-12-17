package com.fitsync.social.domain;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.time.LocalDate;

/**
 * <b>State pattern – the State.</b> One stage of a challenge's life (FR-22), with the rules of that stage:
 * <pre>
 *   Draft ──invite──▶ Inviting ──start (≥ 2 joined)──▶ Active ──finish──▶ Finished
 *     │                  │  └──start (fewer than 2)──▶ Cancelled
 *     └──cancel/start────┴──cancel──────────────────▶ Cancelled
 * </pre>
 * Every action is refused by default; each stage overrides only what it allows. The {@link Challenge} (the Context)
 * hands every action to its current state, which may change the challenge and move it to the next state.
 * <p>
 * Why a State: without it, every method of {@code Challenge} would start with a {@code switch} on the status, and
 * the rules of one stage would be spread over all of them. Here the rules of one stage live in one class.
 */
sealed interface ChallengeState permits Draft, Inviting, Active, Finished, Cancelled {

    ChallengeStatus status();

    /** The creator invites a friend at {@code now}. */
    default Result<Challenge> invite(Challenge challenge, UserId by, UserId friend, Instant now) {
        return Result.failure(SocialErrors.CHALLENGE_INVITE_CLOSED);
    }

    /** An invited person joins. */
    default Result<Challenge> join(Challenge challenge, UserId user) {
        return Result.failure(SocialErrors.CHALLENGE_JOIN_CLOSED);
    }

    /**
     * {@code user} loses their place, invited or joined, because they and the creator no longer want anything to do
     * with each other; returns whether they had one to lose. Once a challenge has started, its places are final.
     */
    default boolean withdraw(Challenge challenge, UserId user) {
        return false;
    }

    /** The creator calls the challenge off. */
    default Result<Challenge> cancel(Challenge challenge, UserId by) {
        return Result.failure(SocialErrors.CHALLENGE_CANCEL_CLOSED);
    }

    /** The start date arrived. */
    default Result<Challenge> start(Challenge challenge, LocalDate today, Instant now) {
        return Result.failure(SocialErrors.CHALLENGE_START_CLOSED);
    }

    /** The end date passed. */
    default Result<Challenge> finish(Challenge challenge, LocalDate today, Instant now) {
        return Result.failure(SocialErrors.CHALLENGE_FINISH_CLOSED);
    }

    /** A participant completed a workout on {@code day}; returns whether it counted. */
    default boolean recordWorkout(Challenge challenge, UserId user, LocalDate day) {
        return false;
    }
}
