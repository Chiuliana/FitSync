package com.fitsync.coaching.contracts;

import java.util.UUID;

/**
 * What other modules may ask Coaching about coach–client links. First reader: Social, for the {@code COACH} privacy
 * level (FR-20).
 */
public interface CoachLinks {

    /** Whether {@code coachId} is the active coach of {@code clientId}; a pending invitation does not count. */
    boolean isActiveCoachOf(UUID coachId, UUID clientId);
}
