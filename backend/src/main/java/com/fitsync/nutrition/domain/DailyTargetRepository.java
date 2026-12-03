package com.fitsync.nutrition.domain;

import java.util.Optional;

/** Port: where the clients' daily targets are kept (FR-12, FR-13); one per client. */
public interface DailyTargetRepository {

    Optional<DailyTarget> findByOwner(ClientId owner);

    /** Inserts the client's target or replaces the previous one. */
    void save(DailyTarget target);
}
