package com.fitsync.training.domain;

/**
 * Where a progression suggestion is in its life (FR-09). Week 5 adds the coach's decisions (FR-18): accepted,
 * modified and blocked.
 */
public enum SuggestionStatus {

    /** Made by the engine after a workout, waiting for the next workout and for the coach, if the client has one. */
    PROPOSED,

    /** A newer workout produced a newer suggestion before this one was used: it is kept as history only. */
    SUPERSEDED,

    /** The coach agreed: the client does the engine's target (FR-18). */
    APPROVED,

    /** The coach changed the weight or reps: the client does the coach's target (FR-18). */
    MODIFIED,

    /** The coach stopped it: the client gets no target for the next workout (FR-18). */
    BLOCKED;

    /** Whether a coach has reviewed this suggestion. */
    public boolean isReviewed() {
        return this == APPROVED || this == MODIFIED || this == BLOCKED;
    }
}
