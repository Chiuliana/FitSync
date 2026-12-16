package com.fitsync.coaching.domain;

import java.util.List;
import java.util.Optional;

/** Port: where coach–client links are kept. Implemented in {@code coaching.infrastructure}. */
public interface CoachClientRepository {

    /** Inserts a new link or saves the answer to, or the end of, an existing one. */
    void save(CoachClient link);

    Optional<CoachClient> findById(CoachClientId id);

    /** The coach's links, the latest invitation first. */
    List<CoachClient> findByCoach(CoachId coach);

    /** The client's links, the latest invitation first. */
    List<CoachClient> findByClient(ClientId client);

    /** The pending or active link between them, if any (at most one). */
    Optional<CoachClient> findLive(CoachId coach, ClientId client);

    /** The client's coach, if they have one (at most one). */
    Optional<CoachClient> findActiveByClient(ClientId client);
}
