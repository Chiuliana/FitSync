package com.fitsync.social.domain;

/**
 * The name of a challenge's stage (FR-22), for storage and the API. The behaviour of each stage is in its
 * {@link ChallengeState} class; this enum only names it.
 */
public enum ChallengeStatus {
    DRAFT,
    INVITING,
    ACTIVE,
    FINISHED,
    CANCELLED;

    /** The state object that holds this stage's rules. */
    ChallengeState toState() {
        return switch (this) {
            case DRAFT -> new Draft();
            case INVITING -> new Inviting();
            case ACTIVE -> new Active();
            case FINISHED -> new Finished();
            case CANCELLED -> new Cancelled();
        };
    }
}
