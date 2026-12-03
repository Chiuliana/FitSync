package com.fitsync.coaching.domain;

import java.util.Optional;

/** Port: where plan assignments are kept (FR-17). Implemented in {@code coaching.infrastructure}. */
public interface PlanAssignmentRepository {

    /** Inserts a new assignment or saves a change of status. */
    void save(PlanAssignment assignment);

    /** The plan the client follows now, if any (at most one). */
    Optional<PlanAssignment> findActiveByClient(ClientId client);
}
