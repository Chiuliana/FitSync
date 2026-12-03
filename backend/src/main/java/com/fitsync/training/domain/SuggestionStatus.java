package com.fitsync.training.domain;

/**
 * Where a progression suggestion is in its life (FR-09). Week 5 adds the coach's decisions (FR-18): accepted,
 * modified and blocked.
 */
public enum SuggestionStatus {

    /** Made by the engine after a workout, waiting for the next workout (and, from week 5, for the coach). */
    PROPOSED,

    /** A newer workout produced a newer suggestion before this one was used: it is kept as history only. */
    SUPERSEDED
}
