package com.fitsync.social.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Stores challenges with their participants (FR-22). */
public interface ChallengeRepository {

    /** Inserts a new challenge or replaces the stored one with the same id, participants included. */
    void save(Challenge challenge);

    Optional<Challenge> findById(ChallengeId id);

    /** The challenges the user was invited to or joined, whatever their stage, the latest created first. */
    List<Challenge> findByUser(UserId user);

    /**
     * The challenges the user joined or was invited to that have started by {@code day} and are not over: where a
     * workout of theirs may count. Goes by the start date, not by the stage, because the job that starts challenges
     * runs only once an hour.
     */
    List<Challenge> findStartedByUser(UserId user, LocalDate day);

    /** The draft and inviting challenges whose start date is {@code today} or earlier: due to start. */
    List<Challenge> findDueToStart(LocalDate today);

    /** Every active challenge; each one decides whether its end date has passed. */
    List<Challenge> findActive();
}
