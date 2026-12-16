package com.fitsync.social.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Stores challenges with their participants (FR-22).
 * <p>
 * <b>Reading or changing.</b> The {@code ...ForChange} methods load challenges to change them, and keep every other
 * change to the same challenges waiting until this one is saved. Without the wait, the job could load an inviting
 * challenge, its creator could cancel it, and the job would then save it as active: the state's rules would have
 * decided on a stage that was already over. The second one now waits and reads what the first one saved. They must
 * be called inside the transaction that saves the challenges, and they lock several challenges always in the same
 * order, so two transactions never wait for each other.
 */
public interface ChallengeRepository {

    /** Inserts a new challenge or replaces the stored one with the same id, participants included. */
    void save(Challenge challenge);

    /** Loads a challenge to read it. */
    Optional<Challenge> findById(ChallengeId id);

    /** The challenges the user was invited to or joined, whatever their stage, the latest created first; to read. */
    List<Challenge> findByUser(UserId user);

    /** One challenge, for an action on it. */
    Optional<Challenge> findForChange(ChallengeId id);

    /** The same challenges as {@link #findByUser}, in no particular order: to remove the user from them. */
    List<Challenge> findByUserForChange(UserId user);

    /**
     * The challenges the user joined or was invited to that have started by {@code day} and are not over: where a
     * workout of theirs may count. Goes by the start date, not by the stage, because the job that starts challenges
     * runs only once an hour.
     */
    List<Challenge> findStartedByUserForChange(UserId user, LocalDate day);

    /**
     * Every challenge that has started by {@code today} and is not over: the ones the job may start, call off or
     * finish. Each one decides whether its time has come.
     */
    List<Challenge> findStartedForChange(LocalDate today);
}
