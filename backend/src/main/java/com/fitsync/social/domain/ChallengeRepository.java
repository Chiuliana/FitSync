package com.fitsync.social.domain;

import java.util.List;
import java.util.Optional;

/** Stores challenges with their participants (FR-22). */
public interface ChallengeRepository {

    /** Inserts a new challenge or replaces the stored one with the same id, participants included. */
    void save(Challenge challenge);

    Optional<Challenge> findById(ChallengeId id);

    /** The challenges the user was invited to or joined, whatever their stage, the latest created first. */
    List<Challenge> findByUser(UserId user);
}
