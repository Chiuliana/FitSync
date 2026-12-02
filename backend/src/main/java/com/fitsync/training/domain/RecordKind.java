package com.fitsync.training.domain;

/**
 * The kinds of personal record (FR-08). Phase 1 detects only the maximum weight; the estimated 1RM and the volume
 * records are Phase 2 (specification, section 2) and will be added here as new constants.
 */
public enum RecordKind {

    /** The heaviest weight lifted in a working set of the exercise. */
    MAX_WEIGHT
}
