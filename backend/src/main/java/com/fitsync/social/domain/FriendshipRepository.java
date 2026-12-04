package com.fitsync.social.domain;

import java.util.List;
import java.util.Optional;

/** Stores friendships (FR-19). */
public interface FriendshipRepository {

    /** Inserts a new friendship or replaces the stored one with the same id. */
    void save(Friendship friendship);

    /** Removes a friendship or a request entirely, e.g. when one of the two blocks the other (FR-19). */
    void delete(FriendshipId id);

    Optional<Friendship> findById(FriendshipId id);

    /** The waiting or accepted friendship between the two people, whoever asked; empty if there is none. */
    Optional<Friendship> findLiveBetween(UserId one, UserId other);

    /** Every friendship the user is part of, asked or received, whatever its status, the latest request first. */
    List<Friendship> findByUser(UserId user);
}
