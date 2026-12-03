package com.fitsync.training.domain;

/**
 * Why the progression engine suggests what it suggests (FR-09; specification, section 7). The screen shows it as a
 * status chip ("Increase", "Hold", "Deload"), and the coach sees it when approving the suggestion.
 */
public enum ProgressionReason {

    /** No progress for 3 sessions in a row: about 10% lighter, to recover and build up again. */
    DELOAD,

    /** The last session was very hard (RPE 9.5 or more) or fell short of the reps: keep the weight. */
    TOO_HARD,

    /** Every top set hit the target reps at RPE 8 or less, two sessions in a row: heavier (or more reps). */
    INCREASE,

    /** Anything else: keep the weight and aim for one more rep. */
    HOLD
}
