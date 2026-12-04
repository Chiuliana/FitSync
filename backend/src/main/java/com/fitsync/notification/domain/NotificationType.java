package com.fitsync.notification.domain;

/** What a notification is about: the five kinds FR-24 lists. */
public enum NotificationType {
    /** A coach assigned a plan to the client (Coaching, {@code PlanAssigned}). */
    NEW_PLAN,
    /** The client beat a personal record (Training, {@code PersonalRecordAchieved}). */
    PERSONAL_RECORD,
    /** The engine proposed the next target for an exercise (Training, {@code ProgressionSuggested}). */
    PROGRESSION_SUGGESTION,
    /** A friend invited the client to a challenge (Social, {@code ChallengeInvited}). */
    CHALLENGE_INVITATION,
    /** A challenge the client joined has ended (Social, {@code ChallengeFinished}). */
    CHALLENGE_FINISHED
}
