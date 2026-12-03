package com.fitsync.training.contracts;

/**
 * The answer to a review: the reviewed suggestion, or why it was refused (contracts carry only JDK types, so the
 * error travels as its stable code and its message).
 */
public record ReviewOutcome(SuggestionSummary suggestion, String errorCode, String errorMessage) {

    public static ReviewOutcome reviewed(SuggestionSummary suggestion) {
        return new ReviewOutcome(suggestion, null, null);
    }

    public static ReviewOutcome refused(String errorCode, String errorMessage) {
        return new ReviewOutcome(null, errorCode, errorMessage);
    }

    public boolean isReviewed() {
        return suggestion != null;
    }
}
