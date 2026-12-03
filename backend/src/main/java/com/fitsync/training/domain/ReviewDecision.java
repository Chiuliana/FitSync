package com.fitsync.training.domain;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.Result;

/** What a coach decides about a proposed suggestion (FR-18). */
public enum ReviewDecision {
    APPROVE,
    MODIFY,
    BLOCK;

    public static Result<ReviewDecision> parse(String raw) {
        return Choices.parse(ReviewDecision.class, raw, TrainingErrors.REVIEW_DECISION_UNKNOWN);
    }
}
